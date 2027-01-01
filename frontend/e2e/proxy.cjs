const proxy = require('../proxy.conf.json');
const port = process.env.CU_E2E_PORT;
if (!port) throw new Error('Use npm run test:e2e');
proxy['/api/**'].target = 'http://127.0.0.1:' + port;
module.exports = proxy;
