import { test, expect } from '@playwright/test';
import { LoginPage } from '../helpers/login.js';
import { OtpForm } from '../helpers/otp-form.js';
import { mailpit } from '../setup/mailpit.js';
import { TEST_PASSWORD } from '../setup/global-setup.js';

const REALM = 'test-client-in-email';

test.describe('Client in OTP email', () => {
  test.beforeEach(async () => {
    await mailpit.deleteAllMessages();
  });

  test('the OTP email template can print the client being logged into', async ({ page }) => {
    const loginPage = new LoginPage(page);
    const otpForm = new OtpForm(page);

    await loginPage.goto(REALM);
    await loginPage.login('client-user', TEST_PASSWORD);
    await otpForm.expectVisible();

    // test-client has no name, so the template falls back to the client ID
    const email = await mailpit.waitForMessage('client-user@test.local');
    expect(email.Text).toContain('client: test-client');
  });
});
