using System.IO;
using System.Windows;

namespace CrosswordPuzzle;
public partial class App : Application
{
    Mutex? guard;
    protected override void OnStartup(StartupEventArgs e)
    {
        base.OnStartup(e);
        if(e.Args.Length==2 && e.Args[0]=="--self-test")
        {
            ShutdownMode=ShutdownMode.OnExplicitShutdown;
            try { File.WriteAllText(e.Args[1],SelfTests.Run()); Shutdown(0); }
            catch(Exception ex) { File.WriteAllText(e.Args[1],ex.ToString()); Shutdown(1); }
            return;
        }
        if(e.Args.Length==2 && e.Args[0]=="--examples")
        {
            ShutdownMode=ShutdownMode.OnExplicitShutdown;
            try { CrosswordPuzzle.MainWindow.Examples(e.Args[1]);Shutdown(0); }
            catch(Exception ex) { Console.Error.WriteLine(ex);Shutdown(1); }
            return;
        }
        guard=new Mutex(true,@"Local\GC.CrosswordPuzzle.1",out bool fresh);
        if(!fresh)
        {
            using var signal=new EventWaitHandle(false,EventResetMode.AutoReset,@"Local\GC.CrosswordPuzzle.Open");
            signal.Set(); Shutdown(); return;
        }
        var window=new MainWindow(Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"CrosswordPuzzle","progress-5000.json"));
        var reopen=new EventWaitHandle(false,EventResetMode.AutoReset,@"Local\GC.CrosswordPuzzle.Open");
        var registration=ThreadPool.RegisterWaitForSingleObject(reopen,(_,_)=>Dispatcher.InvokeAsync(()=>{
            if(window.WindowState==WindowState.Minimized)window.WindowState=WindowState.Normal;
            window.Activate();
        }),null,-1,false);
        window.Closed+=(_,_)=>{registration.Unregister(null);reopen.Dispose();};
        window.Show();
    }
}


