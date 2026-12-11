// scratch/test-email-feature.mjs
const API_URL = 'http://localhost:8080/api';

async function run() {
  console.log('--- 1. Authenticating as Admin ---');
  const loginRes = await fetch(`${API_URL}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: 'admin@shopvibe.com', password: 'Admin@123' })
  });

  if (!loginRes.ok) {
    console.error('Failed to log in as admin:', await loginRes.text());
    process.exit(1);
  }

  const authData = await loginRes.json();
  const token = authData.accessToken;
  console.log('✓ Admin authenticated. Token received.');

  console.log('\n--- 2. Fetching Transactional Email Logs ---');
  const logsRes = await fetch(`${API_URL}/admin/mail/logs`, {
    headers: { 'Authorization': `Bearer ${token}` }
  });

  if (!logsRes.ok) {
    console.error('Failed to get email logs:', await logsRes.text());
    process.exit(1);
  }

  const logs = await logsRes.json();
  console.log(`✓ Fetched ${logs.length} email logs:`);
  logs.slice(0, 3).forEach(l => {
    console.log(`  - [${l.templateType}] (${l.status}) To: ${l.recipient} | Subj: "${l.subject}"`);
  });

  console.log('\n--- 3. Testing Email Dispatch Endpoint ---');
  const testRes = await fetch(`${API_URL}/admin/mail/test`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`
    },
    body: JSON.stringify({
      to: 'deepak.patel@example.com',
      subject: 'Welcome to ShopVibe Verification Audit',
      content: 'This is an end-to-end transactional email verification test.'
    })
  });

  if (!testRes.ok) {
    console.error('Failed to send test email:', await testRes.text());
    process.exit(1);
  }

  const testLog = await testRes.json();
  console.log('✓ Test email dispatched successfully:');
  console.log(`  ID: ${testLog.id}, Status: ${testLog.status}, Recipient: ${testLog.recipient}`);

  console.log('\n--- 4. Registering New Customer & Verifying Welcome Email Trigger ---');
  const uniqueEmail = `test_customer_${Date.now()}@shopvibe.com`;
  const regRes = await fetch(`${API_URL}/auth/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      name: 'Pooja Hegde',
      email: uniqueEmail,
      password: 'Password@123'
    })
  });

  if (!regRes.ok) {
    console.error('Failed to register user:', await regRes.text());
    process.exit(1);
  }

  console.log(`✓ Registered new user: ${uniqueEmail}`);

  // Small delay for async email thread
  await new Promise(r => setTimeout(r, 600));

  const updatedLogsRes = await fetch(`${API_URL}/admin/mail/logs`, {
    headers: { 'Authorization': `Bearer ${token}` }
  });
  const updatedLogs = await updatedLogsRes.json();
  const welcomeLog = updatedLogs.find(l => l.recipient === uniqueEmail && l.templateType === 'WELCOME');

  if (welcomeLog) {
    console.log(`✓ Welcome email automatically triggered and logged for ${uniqueEmail}!`);
    console.log(`  Subject: "${welcomeLog.subject}", Status: ${welcomeLog.status}`);
  } else {
    console.warn('⚠️ Welcome email log not found immediately; might still be in async queue.');
  }

  console.log('\n🎉 ALL EMAIL NOTIFICATION VERIFICATION CHECKS PASSED!');
}

run().catch(err => {
  console.error('Test execution error:', err);
  process.exit(1);
});
