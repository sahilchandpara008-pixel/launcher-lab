// Writes deployable wrangler configs to control/.generated/ for a target (production | preview).
// Usage: node scripts/prepare-config.mjs <target> <d1-database-id>
import { readFileSync, writeFileSync, mkdirSync } from "node:fs";

const [target, dbId] = process.argv.slice(2);
if (!["production", "preview"].includes(target) || !/^[0-9a-f-]{36}$/.test(dbId || "")) {
  console.error("usage: prepare-config.mjs production|preview <d1-database-id>");
  process.exit(1);
}
import { fileURLToPath } from "node:url";
const root = fileURLToPath(new URL("..", import.meta.url));
const read = (f) => JSON.parse(readFileSync(root + f, "utf8").replace(/^\s*\/\/.*$/gm, "").replace(/,(\s*[}\]])/g, "$1"));
const suffix = target === "preview" ? "-preview" : "";
const dbName = "reelhome-admin-db" + suffix;
mkdirSync(root + ".generated", { recursive: true });

const pub = read("wrangler.public.jsonc");
delete pub.$schema;
pub.name = "reelhome-control" + suffix;
pub.main = "../src/public/index.ts";
pub.d1_databases = [{ ...pub.d1_databases[0], database_name: dbName, database_id: dbId, migrations_dir: "../migrations" }];
writeFileSync(root + ".generated/wrangler.public.json", JSON.stringify(pub, null, 2));

const adm = read("wrangler.admin.jsonc");
delete adm.$schema;
adm.name = "reelhome-admin" + suffix;
adm.main = "../src/admin/index.ts";
adm.assets.directory = "../dashboard/dist";
adm.d1_databases = [{ ...adm.d1_databases[0], database_name: dbName, database_id: dbId, migrations_dir: "../migrations" }];
adm.services = [{ binding: "CONTROL", service: pub.name }, { binding: "MOVIES", service: "reelhome-api" }];
adm.vars = { ...adm.vars, ENVIRONMENT: target, PUBLIC_API_URL: `https://${pub.name}.${process.env.WORKERS_SUBDOMAIN || "help-raxmon"}.workers.dev` };
if (target === "preview") delete adm.triggers; // no cron on preview
writeFileSync(root + ".generated/wrangler.admin.json", JSON.stringify(adm, null, 2));
console.log(`configs written for ${target}: ${pub.name}, ${adm.name}, ${dbName}`);
