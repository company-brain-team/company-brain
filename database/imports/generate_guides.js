
const fs = require("node:fs");
const path = require("node:path");

const BASE_DIR = path.resolve(__dirname, "..");

const OUTPUT_DIR = process.env.OUTPUT_DIR ||
    path.join(BASE_DIR, "seed", "guides");

fs.mkdirSync(OUTPUT_DIR, { recursive: true });

const guides = {
    "after-hours-support_v1.md": `# After-hours support

## Support hours

Regular support is available Monday-Friday, 08:00-16:00.

## Emergency support

- Contact the emergency support team.
- Provide your laptop asset tag.
- Describe the problem.
`,

    "after-hours-support_v2.md": `# After-hours support

## Support hours

Regular support is available Monday-Friday, 08:00-16:00.

## Emergency support procedure

1. Locate your laptop asset tag, for example LT-1042.
2. Check whether the issue prevents you from working.
3. Contact the emergency support team.
4. Provide your customer details and asset tag.
5. Describe the issue and any error messages.

## Priority incidents

- Laptop does not start.
- Critical network failure.
- Suspected security incident.

Non-critical issues should be reported during regular support hours.
`,

    "laptop-troubleshooting_v1.md": `# Laptop troubleshooting

## Laptop does not start

1. Connect the power adapter.
2. Check the charging indicator.
3. Disconnect external devices.
4. Try turning on the laptop again.

If the problem continues, contact IT support with your asset tag.
`,

    "vpn-connection_v1.md": `# VPN connection

## Connection problems

1. Check your internet connection.
2. Open the VPN application.
3. Verify your login credentials.
4. Reconnect to the VPN.

Contact IT support if the connection fails repeatedly.
`,

    "password-reset_v1.md": `# Password reset

## Resetting your password

1. Open the company password reset portal.
2. Verify your identity.
3. Create a new secure password.
4. Sign in using the new password.

Never share your password with other users.
`,

    "windows-updates_v1.md": `# Windows updates

## Installing updates

1. Open Windows Settings.
2. Select Windows Update.
3. Check for updates.
4. Install available updates.
5. Restart the laptop if required.

Save your work before restarting.
`,

    "wifi-troubleshooting_v1.md": `# Wi-Fi troubleshooting

## Wireless connection problems

1. Check that Wi-Fi is enabled.
2. Disable airplane mode.
3. Disconnect and reconnect to the network.
4. Restart the laptop.

Contact IT support if the issue continues.
`
};

for (const [filename, content] of Object.entries(guides)) {
    const filepath = path.join(OUTPUT_DIR, filename);

    fs.writeFileSync(filepath, content, "utf8");

    console.log(`Created: ${filename}`);
}

console.log("All guides generated successfully.");
