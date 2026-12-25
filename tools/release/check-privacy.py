"""Keep mobile analytics out of store releases without restricting the website."""
import plistlib
import sys
import zipfile
from pathlib import Path

privacy = plistlib.loads(Path('ios/PipAndMaple/PrivacyInfo.xcprivacy').read_bytes())
if privacy['NSPrivacyTracking'] or privacy['NSPrivacyCollectedDataTypes']:
    sys.exit('Review the iOS privacy manifest: no tracking or data collection expected.')

for root in ('android/src', 'ios/PipAndMaple', 'shared/src'):
    for path in Path(root).rglob('*'):
        if path.suffix in {'.kt', '.swift', '.xml', '.java', '.plist'}:
            text = path.read_text().lower()
            if 'posthog' in text or 'android.permission.internet' in text:
                sys.exit(f'Unexpected mobile analytics or network access in {path}')

if len(sys.argv) > 1:
    with zipfile.ZipFile(sys.argv[1]) as bundle:
        for name in bundle.namelist():
            if name.endswith(('AndroidManifest.xml', '.dex')):
                data = bundle.read(name).lower()
                if b'android.permission.internet' in data or b'posthog' in data:
                    sys.exit(f'Unexpected network permission or analytics in {name}')
