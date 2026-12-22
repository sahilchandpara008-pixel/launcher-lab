# Direct production login

The separate reelhome-panel Worker serves https://reelhome-panel.help-raxmon.workers.dev/login via a service binding to the production admin Worker's PasswordPanel entry point. The original admin and preview hosts continue to use Cloudflare Access. The direct route uses an independent password factor and does not inherit Cloudflare account MFA.

Deploy the D1 migrations and production admin Worker first, preserving the Access settings and existing Worker secrets. Then deploy with npx wrangler deploy -c wrangler.panel.jsonc from control. The panel is not deployed by the existing control workflow.

PANEL_VERIFIERS is a production admin Worker secret containing a JSON array of email, salt and digest records. Prefer a unique random 32-byte base64url password without padding. Use a fresh random 16-byte hex salt string, and PBKDF2-SHA256 over UTF-8 password and UTF-8 salt string, 100000 iterations, 32 bytes in standard base64. The login form accepts pre-provisioned passwords up to 128 characters. Keep plaintext passwords out of source, logs and command arguments. Update the secret through a secure input. Replacing a record with a new salt invalidates that account's existing sessions. Remove a record to revoke direct access. Maintain the full list when rotating. Roles are resolved from OWNER_EMAILS and active D1 admins on each request. Removing an administrator from one sign-in method alone does not revoke the other.

Each session lasts eight hours. Signing out removes its row. Confirm both role boundaries and sign-out after deployments. Never log cookies or password submissions.
