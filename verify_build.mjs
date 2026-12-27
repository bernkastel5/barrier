// verify_build.mjs
// Uses Playwright's HTTP API (no browser binary needed) to verify the APK build
// through the GitHub API. Runs within the sandbox egress (api.github.com allowed).
//
//   node verify_build.mjs
//
// (A browser-based variant, drive_github.mjs, is also provided for environments
//  where the Playwright browser CDN is reachable.)

import { request } from 'playwright';

const OWNER = 'bernkastel5';
const REPO = 'barrier';
const BRANCH = 'arena/aaedcfcb-barrier';
const TOKEN = process.env.GITHUB_TOKEN || process.env.GH_TOKEN;

if (!TOKEN) {
  console.error('Missing GITHUB_TOKEN / GH_TOKEN');
  process.exit(1);
}

const api = await request.newContext({
  baseURL: 'https://api.github.com',
  extraHTTPHeaders: {
    Authorization: `Bearer ${TOKEN}`,
    Accept: 'application/vnd.github+json',
    'X-GitHub-Api-Version': '2022-11-28',
  },
});

function get(path) {
  return api.get(`/repos/${OWNER}/${REPO}${path}`);
}

async function main() {
  // 1) Latest workflow run on the branch (most recent first)
  const runsRes = await get(`/actions/runs?branch=${encodeURIComponent(BRANCH)}&per_page=1`);
  if (runsRes.status() !== 200) {
    console.error('Failed to fetch runs:', runsRes.status(), await runsRes.text());
    process.exit(1);
  }
  const { workflow_runs: runs } = await runsRes.json();
  if (!runs.length) {
    console.error('No workflow runs found for branch', BRANCH);
    process.exit(2);
  }
  const run = runs[0];
  console.log(`Run #${run.run_number} (${run.id}) status=${run.status} conclusion=${run.conclusion}`);
  console.log(`  ${run.html_url}`);

  // 2) Confirm the APK file exists on the branch via the Contents API
  const apkRes = await get(`/contents/app-debug.apk?ref=${encodeURIComponent(BRANCH)}`);
  if (apkRes.status() === 200) {
    const data = await apkRes.json();
    const sizeKb = Math.round((data.size || 0) / 1024);
    console.log(`APK present on ${BRANCH}: ${data.name} (${sizeKb} KB)`);
    console.log(`  download: https://github.com/${OWNER}/${REPO}/raw/${BRANCH}/${data.name}`);
  } else {
    console.error('APK not found on branch (status', apkRes.status(), ')');
    process.exit(3);
  }

  const ok = run.conclusion === 'success';
  console.log(ok ? 'VERIFIED: build succeeded and APK is available.' : 'NOT VERIFIED: build did not succeed.');
  await api.dispose();
  process.exit(ok ? 0 : 4);
}

main().catch((e) => {
  console.error(e);
  process.exit(5);
});
