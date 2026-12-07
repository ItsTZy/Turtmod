// Resonance media helper (Windows 10/11).
//
// Reads the Windows "System Media Transport Controls" sessions (the same data the volume flyout shows) and
// prints them as newline-delimited JSON on stdout. It never records audio and never touches the microphone.
//
// Protocol (stdout):
//   {"t":"sessions","current":"<appId>","list":[{...session...}]}      whenever anything changes
//   {"t":"art","id":"<appId>","key":"<title|artist>","png":"<base64>"}  album art, once per track
//   {"t":"error","message":"..."}
// Commands (stdin, one per line):  toggle <appId> | next <appId> | prev <appId>
// The helper exits as soon as stdin closes, so it can never outlive Minecraft.
//
// Build: helper\build.cmd (uses the C# compiler that ships with Windows' .NET Framework 4.x).

using System;
using System.Collections.Generic;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.IO;
using System.Text;
using System.Threading;
using Windows.Foundation;
using Windows.Media.Control;
using Windows.Storage.Streams;

internal static class ResonanceMedia
{
    private static readonly object OutLock = new object();
    private static GlobalSystemMediaTransportControlsSessionManager manager;
    private static readonly Dictionary<string, string> propsCache = new Dictionary<string, string>();
    private static readonly Dictionary<string, DateTime> propsTime = new Dictionary<string, DateTime>();
    private static readonly Dictionary<string, string> artSent = new Dictionary<string, string>();
    private static readonly Queue<string> commands = new Queue<string>();
    private static volatile bool running = true;

    private static int Main()
    {
        Console.OutputEncoding = new UTF8Encoding(false);
        var stdin = new Thread(ReadCommands) { IsBackground = true, Name = "stdin" };
        stdin.Start();
        try
        {
            manager = Wait(GlobalSystemMediaTransportControlsSessionManager.RequestAsync());
        }
        catch (Exception e)
        {
            Emit("{\"t\":\"error\",\"message\":" + Q("media sessions unavailable: " + e.Message) + "}");
            return 2;
        }

        string last = null;
        DateTime lastEmit = DateTime.MinValue;
        while (running)
        {
            try
            {
                RunCommands();
                string json = Snapshot();
                if (json != last || (DateTime.UtcNow - lastEmit).TotalSeconds > 5)
                {
                    Emit(json);
                    last = json;
                    lastEmit = DateTime.UtcNow;
                }
            }
            catch (Exception e)
            {
                Emit("{\"t\":\"error\",\"message\":" + Q(e.Message) + "}");
                Thread.Sleep(1000);
            }
            Thread.Sleep(200);
        }
        return 0;
    }

    private static string Snapshot()
    {
        var sb = new StringBuilder(512);
        var current = manager.GetCurrentSession();
        sb.Append("{\"t\":\"sessions\",\"current\":").Append(Q(current != null ? current.SourceAppUserModelId : "")).Append(",\"list\":[");
        bool first = true;
        foreach (var s in manager.GetSessions())
        {
            string id = s.SourceAppUserModelId ?? "";
            string props = Props(s, id);
            if (props == null) continue;
            var tl = s.GetTimelineProperties();
            var pb = s.GetPlaybackInfo();
            double rate = 1.0;
            try { if (pb.PlaybackRate.HasValue) rate = pb.PlaybackRate.Value; } catch { }
            if (!first) sb.Append(',');
            first = false;
            sb.Append("{\"id\":").Append(Q(id))
              .Append(',').Append(props)
              .Append(",\"status\":").Append(Q(pb.PlaybackStatus.ToString()))
              .Append(",\"rate\":").Append(rate.ToString("0.###", System.Globalization.CultureInfo.InvariantCulture))
              .Append(",\"positionMs\":").Append((long)tl.Position.TotalMilliseconds)
              .Append(",\"startMs\":").Append((long)tl.StartTime.TotalMilliseconds)
              .Append(",\"endMs\":").Append((long)tl.EndTime.TotalMilliseconds)
              .Append(",\"updatedEpochMs\":").Append(tl.LastUpdatedTime.ToUnixTimeMilliseconds())
              .Append(",\"canNext\":").Append(pb.Controls.IsNextEnabled ? "true" : "false")
              .Append(",\"canPrev\":").Append(pb.Controls.IsPreviousEnabled ? "true" : "false")
              .Append(",\"canToggle\":").Append(pb.Controls.IsPlayPauseToggleEnabled ? "true" : "false")
              .Append('}');
        }
        sb.Append("]}");
        return sb.ToString();
    }

    /** Media properties are fetched at most every 750 ms per session (they only change on track change). */
    private static string Props(GlobalSystemMediaTransportControlsSession s, string id)
    {
        string cached;
        DateTime t;
        if (propsCache.TryGetValue(id, out cached) && propsTime.TryGetValue(id, out t) && (DateTime.UtcNow - t).TotalMilliseconds < 750)
            return cached;
        GlobalSystemMediaTransportControlsSessionMediaProperties p;
        try { p = Wait(s.TryGetMediaPropertiesAsync()); }
        catch { return cached; }
        if (p == null) return cached;
        string json = "\"title\":" + Q(p.Title) + ",\"artist\":" + Q(p.Artist) + ",\"album\":" + Q(p.AlbumTitle)
                      + ",\"albumArtist\":" + Q(p.AlbumArtist) + ",\"track\":" + p.TrackNumber;
        propsCache[id] = json;
        propsTime[id] = DateTime.UtcNow;
        string key = (p.Title ?? "") + "|" + (p.Artist ?? "");
        string sentKey;
        if (p.Thumbnail != null && (!artSent.TryGetValue(id, out sentKey) || sentKey != key))
        {
            artSent[id] = key;
            SendArt(id, key, p.Thumbnail);
        }
        return json;
    }

    private static void SendArt(string id, string key, IRandomAccessStreamReference thumb)
    {
        try
        {
            using (var stream = Wait(thumb.OpenReadAsync()))
            {
                ulong size = stream.Size;
                if (size == 0 || size > 16 * 1024 * 1024) return;
                byte[] bytes;
                using (var reader = new DataReader(stream.GetInputStreamAt(0)))
                {
                    Wait(reader.LoadAsync((uint)size));
                    bytes = new byte[size];
                    reader.ReadBytes(bytes);
                }
                using (var input = new MemoryStream(bytes))
                using (var image = Image.FromStream(input))
                {
                    // Some players (Spotify) add letterbox bars to the thumbnail; crop the centre square.
                    int side = Math.Min(image.Width, image.Height);
                    var src = new Rectangle((image.Width - side) / 2, (image.Height - side) / 2, side, side);
                    using (var bmp = new Bitmap(128, 128, PixelFormat.Format32bppArgb))
                    {
                        using (var g = Graphics.FromImage(bmp))
                        {
                            g.InterpolationMode = InterpolationMode.HighQualityBicubic;
                            g.PixelOffsetMode = PixelOffsetMode.HighQuality;
                            g.DrawImage(image, new Rectangle(0, 0, 128, 128), src, GraphicsUnit.Pixel);
                        }
                        using (var output = new MemoryStream())
                        {
                            bmp.Save(output, ImageFormat.Png);
                            Emit("{\"t\":\"art\",\"id\":" + Q(id) + ",\"key\":" + Q(key) + ",\"png\":\"" + Convert.ToBase64String(output.ToArray()) + "\"}");
                        }
                    }
                }
            }
        }
        catch (Exception e)
        {
            Emit("{\"t\":\"error\",\"message\":" + Q("album art: " + e.Message) + "}");
        }
    }

    private static void ReadCommands()
    {
        try
        {
            string line;
            while ((line = Console.In.ReadLine()) != null)
                lock (commands) commands.Enqueue(line.Trim());
        }
        catch { }
        running = false; // Minecraft closed our stdin: exit
    }

    private static void RunCommands()
    {
        while (true)
        {
            string cmd;
            lock (commands) { if (commands.Count == 0) return; cmd = commands.Dequeue(); }
            int sp = cmd.IndexOf(' ');
            if (sp <= 0) continue;
            string verb = cmd.Substring(0, sp), id = cmd.Substring(sp + 1);
            foreach (var s in manager.GetSessions())
            {
                if (s.SourceAppUserModelId != id) continue;
                try
                {
                    if (verb == "toggle") Wait(s.TryTogglePlayPauseAsync());
                    else if (verb == "next") Wait(s.TrySkipNextAsync());
                    else if (verb == "prev") Wait(s.TrySkipPreviousAsync());
                }
                catch { }
            }
        }
    }

    private static T Wait<T>(IAsyncOperation<T> op)
    {
        var deadline = DateTime.UtcNow.AddSeconds(5);
        while (op.Status == AsyncStatus.Started)
        {
            if (DateTime.UtcNow > deadline) { op.Cancel(); throw new TimeoutException("WinRT call timed out"); }
            Thread.Sleep(2);
        }
        if (op.Status == AsyncStatus.Error) throw new Exception("WinRT error 0x" + op.ErrorCode.HResult.ToString("X8"));
        return op.GetResults();
    }

    private static void Emit(string line)
    {
        lock (OutLock)
        {
            Console.Out.Write(line);
            Console.Out.Write('\n');
            Console.Out.Flush();
        }
    }

    private static string Q(string s)
    {
        if (s == null) return "\"\"";
        var sb = new StringBuilder(s.Length + 2);
        sb.Append('"');
        foreach (char c in s)
        {
            switch (c)
            {
                case '"': sb.Append("\\\""); break;
                case '\\': sb.Append("\\\\"); break;
                case '\n': sb.Append("\\n"); break;
                case '\r': sb.Append("\\r"); break;
                case '\t': sb.Append("\\t"); break;
                default:
                    if (c < 0x20) sb.Append("\\u").Append(((int)c).ToString("x4"));
                    else sb.Append(c);
                    break;
            }
        }
        return sb.Append('"').ToString();
    }
}
