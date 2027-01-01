#!/usr/bin/env node
/**
 * Command-Line Promotion Trigger for «دوائي» (Dawai).
 *
 * Triggers `.github/workflows/promote-release.yml` directly via your existing Git credentials
 * (zero browser clicks, zero extra tokens, zero rebuilds, self-cleaning temporary trigger tag).
 *
 * Usage:
 *   node scripts/promote_release.mjs                  # Promote latest tested v<N> to production (25% staged)
 *   node scripts/promote_release.mjs --full           # Promote latest tested v<N> to production (100% full)
 *   node scripts/promote_release.mjs --complete       # Expand active staged rollout on production to 100%
 *   node scripts/promote_release.mjs --halt           # Emergency pause active staged rollout on production
 *   node scripts/promote_release.mjs --version 12 --percent 50 --priority 4
 *   node scripts/promote_release.mjs --full --dry-run # Preview resolved tag without pushing
 */

import fs from "node:fs";
import path from "node:path";
import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";

const VALID_ACTIONS = Object.freeze(["rollout", "complete", "halt"]);
const VALID_TRACKS = Object.freeze(["production", "alpha", "beta"]);
const PROMOTE_TAG_RE = /^promote-(rollout|complete|halt)-(production|alpha|beta)-v(latest|\d+)-pct(\d+)-p([0-5])-(\d+)$/;

export function buildPromoteTriggerTag({
  action = "rollout",
  track = "production",
  versionCode = "latest",
  rolloutPercent = 25,
  inAppUpdatePriority = 2,
  epochSeconds = Math.floor(Date.now() / 1000)
} = {}) {
  const cleanAction = String(action || "rollout").trim().toLowerCase();
  if (!VALID_ACTIONS.includes(cleanAction)) {
    throw new Error(`Invalid action '${action}'. Expected one of: ${VALID_ACTIONS.join(", ")}`);
  }
  const cleanTrack = String(track || "production").trim().toLowerCase();
  if (!VALID_TRACKS.includes(cleanTrack)) {
    throw new Error(`Invalid target track '${track}'. Expected one of: ${VALID_TRACKS.join(", ")}`);
  }
  const rawVer = String(versionCode ?? "latest").trim().toLowerCase().replace(/^v/, "");
  const cleanVer = rawVer === "latest" || rawVer === "" || rawVer === "0"
    ? "latest"
    : (/^\d+$/.test(rawVer) ? String(parseInt(rawVer, 10)) : null);
  if (!cleanVer) {
    throw new Error(`Invalid versionCode '${versionCode}'. Expected positive integer or 'latest'.`);
  }
  const numericPct = Number(rolloutPercent);
  const cleanPct = cleanAction === "complete"
    ? 100
    : (Number.isFinite(numericPct) ? Math.min(100, Math.max(1, Math.trunc(numericPct))) : 25);
  const cleanPriority = Math.min(5, Math.max(0, Math.trunc(Number(inAppUpdatePriority ?? 2) || 0)));
  const cleanEpoch = Math.max(1, Math.trunc(Number(epochSeconds) || Math.floor(Date.now() / 1000)));

  return `promote-${cleanAction}-${cleanTrack}-v${cleanVer}-pct${cleanPct}-p${cleanPriority}-${cleanEpoch}`;
}

export function parsePromoteTriggerTag(tagName) {
  const raw = String(tagName || "").trim();
  const m = raw.match(PROMOTE_TAG_RE);
  if (!m) {
    throw new Error(`Invalid promote trigger tag format: '${tagName}'`);
  }
  return {
    rolloutAction: m[1],
    targetTrack: m[2],
    versionCode: m[3],
    rolloutPercentage: m[4],
    inAppUpdatePriority: m[5],
    epochSeconds: Number(m[6])
  };
}

function resolveGitBinary() {
  if (process.platform === "win32") {
    const candidates = [
      "C:\\Program Files\\Git\\cmd\\git.exe",
      "C:\\Program Files (x86)\\Git\\cmd\\git.exe"
    ];
    for (const c of candidates) {
      if (fs.existsSync(c)) return c;
    }
  }
  return "git";
}

function resolveRepoRoot() {
  const __dirname = path.dirname(fileURLToPath(import.meta.url));
  const candidates = [
    path.resolve(__dirname, ".."),
    process.cwd()
  ];
  for (const cand of candidates) {
    if (fs.existsSync(path.join(cand, ".github", "workflows", "promote-release.yml"))) {
      return cand;
    }
  }
  throw new Error(`Could not locate Dawai repo root. Checked: ${candidates.join(", ")}`);
}

function runGit(gitBin, repoRoot, args, { stdio = "pipe" } = {}) {
  return execFileSync(gitBin, ["-C", repoRoot, ...args], {
    encoding: "utf8",
    stdio
  });
}

function findHighestReleaseVersionTag(gitBin, repoRoot) {
  const raw = runGit(gitBin, repoRoot, ["tag", "-l", "v*"]);
  let best = 0;
  for (const line of raw.split(/\r?\n/)) {
    const m = line.trim().match(/^v(\d+)$/);
    if (m) {
      const n = parseInt(m[1], 10);
      if (Number.isFinite(n) && n > best) best = n;
    }
  }
  return best;
}

function parseCliFlags(argv) {
  const opts = {
    action: "rollout",
    track: "production",
    versionCode: "latest",
    rolloutPercent: 25,
    inAppUpdatePriority: 2,
    dryRun: false
  };
  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i];
    if (arg === "--full") {
      opts.rolloutPercent = 100;
    } else if (arg === "--complete") {
      opts.action = "complete";
      opts.rolloutPercent = 100;
    } else if (arg === "--halt") {
      opts.action = "halt";
    } else if (arg === "--dry-run") {
      opts.dryRun = true;
    } else if (arg === "--version" && argv[i + 1]) {
      opts.versionCode = argv[++i];
    } else if (arg === "--percent" && argv[i + 1]) {
      opts.rolloutPercent = Number(argv[++i]);
    } else if (arg === "--track" && argv[i + 1]) {
      opts.track = argv[++i];
    } else if (arg === "--priority" && argv[i + 1]) {
      opts.inAppUpdatePriority = Number(argv[++i]);
    } else if (arg === "--help" || arg === "-h") {
      console.log([
        "Usage: node scripts/promote_release.mjs [options]",
        "  (default)              Promote latest tested v<N> to production at 25% staged rollout",
        "  --full                 Promote at 100% full rollout immediately",
        "  --percent <1..100>     Custom staged rollout percentage",
        "  --complete             Expand an active staged rollout to 100%",
        "  --halt                 Emergency pause an active staged rollout",
        "  --version <N|latest>   Specific versionCode to promote (default: latest release tag)",
        "  --track <production|alpha|beta>  Destination Play track (default: production)",
        "  --priority <0..5>      Play In-App Update priority (0-3 Flexible, 4-5 Immediate; default: 2)",
        "  --dry-run              Preview trigger tag without pushing to GitHub"
      ].join("\n"));
      process.exit(0);
    }
  }
  return opts;
}

function main(argv) {
  const opts = parseCliFlags(argv);
  const gitBin = resolveGitBinary();
  const repoRoot = resolveRepoRoot();

  console.log("Fetching latest release tags from origin...");
  runGit(gitBin, repoRoot, ["fetch", "--tags", "origin"]);

  const highestTagCode = findHighestReleaseVersionTag(gitBin, repoRoot);
  if (highestTagCode <= 0) {
    throw new Error("No v<N> release tags found in repository. Run at least one build on main first.");
  }

  const explicitNum = /^\d+$/.test(String(opts.versionCode).replace(/^v/i, ""))
    ? parseInt(String(opts.versionCode).replace(/^v/i, ""), 10)
    : 0;
  const anchorCode = explicitNum > 0 ? explicitNum : highestTagCode;
  const anchorRef = `v${anchorCode}^{commit}`;

  runGit(gitBin, repoRoot, ["rev-parse", "--verify", anchorRef]);

  const encodedVersion = explicitNum > 0
    ? String(explicitNum)
    : (opts.action === "rollout" ? String(highestTagCode) : "latest");

  const triggerTag = buildPromoteTriggerTag({
    action: opts.action,
    track: opts.track,
    versionCode: encodedVersion,
    rolloutPercent: opts.rolloutPercent,
    inAppUpdatePriority: opts.inAppUpdatePriority
  });

  const parsed = parsePromoteTriggerTag(triggerTag);
  console.log("-----------------------------------------------------------------------");
  console.log(`Target Track     : Google Play '${parsed.targetTrack}'`);
  console.log(`Action / Rollout : ${parsed.rolloutAction} (${parsed.rolloutAction === "halt" ? "paused" : `${parsed.rolloutPercentage}%`})`);
  console.log(`Version Code     : ${parsed.versionCode === "latest" ? `latest active (anchor v${anchorCode})` : `v1.${parsed.versionCode} (versionCode=${parsed.versionCode})`}`);
  console.log(`Update Priority  : ${parsed.inAppUpdatePriority} (${Number(parsed.inAppUpdatePriority) >= 4 ? "IMMEDIATE" : "FLEXIBLE"})`);
  console.log(`Trigger Tag      : ${triggerTag} -> ${anchorRef}`);
  console.log("-----------------------------------------------------------------------");

  if (opts.dryRun) {
    console.log("DRY RUN: No tag created or pushed.");
    return;
  }

  runGit(gitBin, repoRoot, ["tag", triggerTag, anchorRef]);
  try {
    runGit(gitBin, repoRoot, ["push", "origin", `refs/tags/${triggerTag}`], { stdio: "inherit" });
  } finally {
    try {
      runGit(gitBin, repoRoot, ["tag", "-d", triggerTag]);
    } catch {
      // Ignore cleanup error
    }
  }
  console.log("Triggered 'Promote Tested Release to Google Play' on GitHub Actions.");
  console.log(`The temporary tag '${triggerTag}' will auto-delete from GitHub once the workflow finishes (~25s).`);
}

const isDirectCli = process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url);
if (isDirectCli) {
  try {
    main(process.argv.slice(2));
  } catch (err) {
    console.error(`Promote CLI Error: ${err.message}`);
    process.exit(1);
  }
}
