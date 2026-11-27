const fs = require('node:fs');
const path = require('node:path');

const manifestPath = path.join('android', 'app', 'src', 'main', 'AndroidManifest.xml');
if (!fs.existsSync(manifestPath)) {
  throw new Error('AndroidManifest.xml not found. Run "npx cap add android" first.');
}

let manifest = fs.readFileSync(manifestPath, 'utf8');
const cameraPermission = '<uses-permission android:name="android.permission.CAMERA" />';
if (!manifest.includes('android.permission.CAMERA')) {
  manifest = manifest.replace('<manifest ', '<manifest ');
  const applicationTag = manifest.indexOf('<application');
  if (applicationTag === -1) throw new Error('Could not locate <application> in AndroidManifest.xml');
  manifest = manifest.slice(0, applicationTag) + '    ' + cameraPermission + '\\n    ' + manifest.slice(applicationTag);
}
fs.writeFileSync(manifestPath, manifest);
console.log('Added Android CAMERA permission for WebView getUserMedia.');
