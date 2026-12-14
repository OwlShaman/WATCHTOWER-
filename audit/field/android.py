"""Run one private shard on a dedicated, isolated Android test install."""
import json, os, re, subprocess, sys
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'validation/field'))
from trial import digest, encode, filehash, require, validate

PACKAGE='org.watchtower.alert.reserve'
def run(serial,root,dest,number,seal_digest,test_apk_digest):
    os.umask(0o077)
    def adb(*args,data=None,timeout=120):
        return subprocess.run(['adb','-s',serial,*args],input=data,stdout=subprocess.PIPE,
                              stderr=subprocess.PIPE,timeout=timeout,check=True).stdout
    def shell(*args):
        return adb('shell',*args).decode().strip()
    def offline():
        require(shell('settings get global airplane_mode_on')=='1','Airplane mode must be on')
        require(shell('settings get global wifi_on')=='0','Disable Wi-Fi on the test install')
        require(re.search(r'Active default network:\s*(?:none|null|-1)\s*$',shell('dumpsys connectivity'),re.I|re.M),
                'Cannot verify absence of default network')
    def installed(package):
        path=shell('pm path '+package)
        require(re.fullmatch(r'package:/[a-zA-Z0-9_/=+.~-]+\.apk',path),'Single installed APK required')
        return digest(adb('exec-out','cat',path[8:]))
    root=Path(root);dest=Path(dest)
    dest.mkdir(mode=0o700,exist_ok=True)
    raw=(root/'manifest.json').read_bytes()
    require(digest(raw)==seal_digest,'Wrong manifest')
    manifest=json.loads(raw)
    name='%06d.jsonl'%int(number)
    payload=(root/name).read_bytes()
    require(digest(payload)==manifest['files'][name],'Wrong shard')
    answer=dest/name
    record=answer.with_suffix('.device.json')
    require(not answer.exists() and not record.exists(),'Archive existing attempt first')
    offline()
    require(installed(PACKAGE)==manifest['apk'] and installed(PACKAGE+'.test')==test_apk_digest,'Wrong APK pair')
    device={p:shell('getprop '+p) for p in ('ro.build.fingerprint','ro.product.model','ro.build.version.sdk','ro.kernel.qemu')}
    device.update(apk=manifest['apk'],test=test_apk_digest,seal=seal_digest,shard=name)
    # A dedicated disposable install is required. Never clear user app data.
    prefix='run-as '+PACKAGE+' '
    shell(prefix+'mkdir -p files')
    shell(prefix+'sh -c "test ! -e files/audit.jsonl && test ! -e files/answers.jsonl"')
    shell(prefix+'mkdir files/audit.lock')
    try:
        adb('shell','-T',prefix+'sh -c "set -C; cat > files/audit.jsonl"',data=payload)
        status=adb('shell','am instrument -w -e strixAudit yes '+PACKAGE+'.test/org.watchtower.alert.ReleaseSmoke',timeout=7200)
        with answer.open('xb') as out:
            out.write(adb('exec-out','run-as',PACKAGE,'cat','files/answers.jsonl'))
        require(b'STRIX_AUDIT_COMPLETE' in status,'Instrumentation incomplete, retain failure')
        offline()
        device.update(turns=validate(root/name,answer),responses=filehash(answer),network_checks='pre/post')
        with record.open('xb') as out:out.write(encode(device))
    finally:
        shell(prefix+'rm -f files/audit.jsonl files/answers.jsonl')
        shell(prefix+'rmdir files/audit.lock')
if __name__=='__main__':
    run(*sys.argv[1:])
