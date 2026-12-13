"""Exercise the actual single-file export under the runner's headless Chrome, with no server."""
import pathlib,shutil,tempfile,subprocess
from portable_kit import package
chrome=shutil.which("google-chrome") or shutil.which("chromium")
if not chrome: raise SystemExit("Desktop test needs Chromium or Chrome")
src=pathlib.Path("app/src/main/assets/reserve")
out=pathlib.Path("build/previews");out.mkdir(exist_ok=True,parents=True)
with tempfile.TemporaryDirectory() as d:
    work=pathlib.Path(d)
    html=work/"FieldKit.html"
    package(lambda n:(src/n).read_text(),html)
    probe="""<script>
    function checkFieldKit(ok){if(!ok)throw Error('Desktop kit assertion failed')}
    try{
        checkFieldKit(document.querySelector('main h1').textContent==='Your field kit');
        go("stores");actions.people();document.querySelector("#count").value="4";document.querySelector("#nd").value="90";actions.savePlan();
        checkFieldKit(totals().waterGap===360);
        function stock(k,n){actions.newItem("");document.querySelector("#kind").value=k;document.querySelector("#kind").onchange();document.querySelector("#qty").value=n;actions.storeItem()}
        stock("case40",12);stock("rice",46);stock("beans",21);
        go("garden");actions.newBed();document.querySelector("#planted").value=plus(today(),-10);actions.saveBed();actions.plant(0);actions.picked();checkFieldKit(live(state.beds[0])===23);
        go("ask");document.querySelector("#query").value="buddy cut his leg";document.querySelector("#query").oninput();actions.best();checkFieldKit(document.querySelector('#guideResults').innerText.includes('bleeding'));
        actions.example(0);checkFieldKit(document.querySelector('.waterAns').innerText.includes('14 full days'));
        go("log");document.querySelector("#task").value="Check the pantry dates";actions.addTask();
        checkFieldKit(checkState(JSON.parse(localStorage.getItem(key))).stock.length===3);
        go("home");document.title="WATCHTOWER_DESKTOP_OK";
    }catch(e){document.title="WATCHTOWER_DESKTOP_FAILED "+e.message}
    </script>"""
    html.write_text(html.read_text().replace("</body>",probe+"</body>"))
    args=[chrome,"--headless=new","--disable-background-networking","--disable-gpu","--no-first-run","--no-default-browser-check","--disable-dev-shm-usage","--window-size=1380,910","--user-data-dir="+str(work/"browser"),"--virtual-time-budget=3000","--screenshot="+str((out/"desktop.png").absolute()),"--dump-dom",html.as_uri()]
    result=subprocess.run(args,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=60)
    page=result.stdout.decode(errors="replace")
    if "<title>WATCHTOWER_DESKTOP_OK</title>" not in page and (out/"desktop.png").exists() and result.returncode==0:
        # Some Chrome builds process just the first of two headless output modes.
        args=[a for a in args if not a.startswith("--screenshot=")]
        args=[a if not a.startswith("--user-data-dir=") else "--user-data-dir="+str(work/"verify") for a in args]
        result=subprocess.run(args,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=60)
        page=result.stdout.decode(errors="replace")
    if "<title>WATCHTOWER_DESKTOP_OK</title>" not in page:
        print("Reserve desktop failed",result.returncode,result.stderr[-360:],page[page.find("<title>"):page.find("</title>")+8])
        raise SystemExit(1)
    print("Reserve desktop offline export passed")

