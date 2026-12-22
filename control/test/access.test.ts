import { beforeAll, expect, it } from 'vitest';
import { exportJWK, generateKeyPair, SignJWT } from 'jose';
import { authenticate } from '../src/admin/auth';
import type { AdminEnv } from '../src/admin/env';

let env: AdminEnv;
let signer: Awaited<ReturnType<typeof generateKeyPair>>['privateKey'];
beforeAll(async () => {
  const pair = await generateKeyPair('RS256');
  signer = pair.privateKey;
  env = {
    ENVIRONMENT: 'local', ACCESS_TEAM_DOMAIN: 'team.example', ACCESS_AUD: 'dashboard',
    OWNER_EMAILS: 'owner@example.com',
    ACCESS_TEST_JWKS: JSON.stringify({keys:[await exportJWK(pair.publicKey)]}),
    DB: {prepare: () => ({bind: (email: string) => ({
      first: async () => email === 'admin@example.com' ? {role:'ADMINISTRATOR', status:'active'} : null,
      run: async () => ({})
    })})}
  } as unknown as AdminEnv;
});
async function login(email:string, audience='dashboard') {
  const token = await new SignJWT({email}).setProtectedHeader({alg:'RS256'})
    .setAudience(audience).setIssuer('https://team.example').setExpirationTime('2m').sign(signer);
  return authenticate(new Request('https://admin.example', {headers:{'cf-access-jwt-assertion':token}}),env);
}
it('gives the configured owner full access', async () => {
  expect((await login('owner@example.com')).permissions).toContain('*');
});
it('keeps administrator privileges separate from ownership', async () => {
  const admin = await login('admin@example.com');
  expect(admin.role).toBe('ADMINISTRATOR');
  expect(admin.permissions).not.toContain('*');
});
it('rejects a verified address without a role', async () => {
  await expect(login('other@example.com')).rejects.toMatchObject({status:403});
});
it('rejects a token for a different admin environment', async () => {
  await expect(login('owner@example.com','preview')).rejects.toMatchObject({status:401});
});
