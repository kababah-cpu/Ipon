const fs = require('fs');
const path = require('path');
fs.mkdirSync(path.join(__dirname, '..', 'www'), { recursive: true });
fs.copyFileSync(path.join(__dirname, '..', 'index.html'), path.join(__dirname, '..', 'www', 'index.html'));
console.log('Prepared Ipon web app for Capacitor.');
