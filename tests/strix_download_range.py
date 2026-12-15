"""Compile the actual pure-Java resume validator extracted from ReserveActivity."""
from pathlib import Path
import subprocess
import tempfile

source = Path("app/src/main/java/org/watchtower/alert/ReserveActivity.java").read_text()
helper = source[source.index("final class StrixDownloadRange {"):]
cases = """
public class ResumeTest {
    static void ok(long offset,int status,String range,long length,String encoding) throws Exception {
        StrixDownloadRange.validate(offset,3654467584L,status,range,length,encoding);
    }
    static void reject(long offset,int status,String range,long length,String encoding) throws Exception {
        try { ok(offset,status,range,length,encoding); }
        catch(java.io.IOException expected){return;}
        throw new AssertionError("Invalid response accepted");
    }
    public static void main(String[] args) throws Exception {
        long offset=3250000000L,remaining=404467584L;
        String correct="bytes 3250000000-3654467583/3654467584";
        ok(0,200,null,3654467584L,null);
        ok(offset,206,correct,remaining,"identity");
        ok(offset,206,correct,-1,null);
        reject(offset,200,null,3654467584L,null);
        reject(offset,206,"bytes 0-3654467583/3654467584",remaining,null);
        reject(offset,206,correct,remaining-1,null);
        reject(offset,206,correct,remaining,"gzip");
        reject(offset,206,null,remaining,null);
        reject(0,200,null,1,null);
        reject(-1,206,correct,remaining,null);
        reject(3654467584L,206,correct,0,null);
        System.out.println("Advanced download: 11 range validation cases passed");
    }
}
"""
with tempfile.TemporaryDirectory() as tmp:
    root=Path(tmp)
    (root/"StrixDownloadRange.java").write_text("import java.io.IOException;\n"+helper)
    (root/"ResumeTest.java").write_text(cases)
    subprocess.run(["javac","StrixDownloadRange.java","ResumeTest.java"],cwd=root,check=True)
    subprocess.run(["java","ResumeTest"],cwd=root,check=True)
