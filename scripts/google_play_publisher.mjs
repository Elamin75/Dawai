#!/usr/bin/env node
/**
 * Zero-Dependency Google Play Android Developer API v3 Publisher for «دوائي» (Dawai).
 *
 * Uses built-in Node.js (`node:crypto`, `node:fs`, `fetch`) with zero external npm dependencies:
 * - `upload-internal`: Uploads `Dawai.aab`, R8 `mapping.txt`, and bilingual `ar` / `en-US`
 *   release notes from `app/src/main/assets/release_notes.json` directly to Google Play's
 *   `internal` track (instant ~1-5 minute delivery with zero review delay).
 * - `resolve-version`: Resolves the latest tested `versionCode` from a Google Play track.
 * - `promote`: Promotes an already-tested `versionCode` (zero rebuild) to `production`, `alpha`,
 *   or `beta` with staged rollout (`1-99%`), full rollout (`100%` / `complete`), or emergency `halt`,
 *   plus configurable `inAppUpdatePriority` (`0..5`).
 */

import fs from "node:fs";
import path from "node:path";
import crypto from "node:crypto";
import { fileURLToPath } from "node:url";

export const DEFAULT_PACKAGE_NAME = "com.dawai.app";
export const VALID_PLAY_TRACKS = Object.freeze(["internal", "alpha", "beta", "production"]);
export const MAX_PLAY_RELEASE_NOTES_CHARS = 500;
const ANDROID_PUBLISHER_SCOPE = "https://www.googleapis.com/auth/androidpublisher";
const API_BASE = "https://androidpublisher.googleapis.com/androidpublisher/v3";
const UPLOAD_BASE = "https://androidpublisher.googleapis.com/upload/androidpublisher/v3";
const EMOJI_RE = /[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}]/gu;

function base64UrlEncode(input) {
  const buf = Buffer.isBuffer(input) ? input : Buffer.from(String(input), "utf8");
  return buf.toString("base64").replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");
}

function safeTruncateUtf16(str, maxLen) {
  const s = String(str || "");
  if (s.length <= maxLen) return s;
  let cut = Math.max(0, maxLen - 1);
  if (cut > 0) {
    const code = s.charCodeAt(cut - 1);
    if (code >= 0xd800 && code <= 0xdbff) {
      cut -= 1;
    }
  }
  return `${s.slice(0, cut).trimEnd()}…`;
}

/**
 * Formats bullet lines into a Play Console compliant release notes string (< 500 chars,
 * zero raw `&`, `<`, `>`, and zero decorative emojis).
 */
export function sanitizePlayReleaseNoteText(bullets, maxChars = 495) {
  const limit = Math.min(MAX_PLAY_RELEASE_NOTES_CHARS - 1, Math.max(40, Number(maxChars || 495)));
  const items = (Array.isArray(bullets) ? bullets : [])
    .map((line) =>
      String(line || "")
        .replace(EMOJI_RE, "")
        .replace(/&/g, "and")
        .replace(/[<>]/g, "")
        .replace(/\s+/g, " ")
        .trim()
    )
    .filter(Boolean)
    .map((line) => (line.startsWith("•") ? line : `• ${line}`));

  if (items.length === 0) return "";
  const lines = [];
  let lengthSoFar = 0;
  for (const item of items) {
    const sep = lines.length > 0 ? 1 : 0;
    if (lengthSoFar + sep + item.length <= limit) {
      lines.push(item);
      lengthSoFar += sep + item.length;
    } else if (lines.length === 0) {
      lines.push(safeTruncateUtf16(item, limit));
      break;
    } else {
      break;
    }
  }
  return lines.join("\n");
}

/**
 * Builds Google Play API `releaseNotes` array (`ar` + `en-US`) from `release_notes.json`.
 */
export function buildPlayLocalizedReleaseNotes(releaseNotesObj) {
  const src = releaseNotesObj && typeof releaseNotesObj === "object" ? releaseNotesObj : {};
  const arList = Array.isArray(src.ar) && src.ar.length > 0
    ? src.ar
    : (Array.isArray(src.releaseNotesAr) ? src.releaseNotesAr : []);
  const enList = Array.isArray(src.en) && src.en.length > 0
    ? src.en
    : (Array.isArray(src.releaseNotesEn) ? src.releaseNotesEn : []);

  const out = [];
  const arText = sanitizePlayReleaseNoteText(arList);
  const enText = sanitizePlayReleaseNoteText(enList);
  if (arText) out.push({ language: "ar", text: arText });
  if (enText) out.push({ language: "en-US", text: enText });
  return out;
}

export function extractHighestVersionCodeFromTrack(trackData, preferredStatuses = null) {
  const releases = Array.isArray(trackData?.releases) ? trackData.releases : [];
  const statusSet = Array.isArray(preferredStatuses) && preferredStatuses.length > 0
    ? new Set(preferredStatuses.map((s) => String(s).toLowerCase()))
    : null;
  let best = 0;
  for (const rel of releases) {
    if (statusSet && !statusSet.has(String(rel?.status || "").toLowerCase())) continue;
    const codes = Array.isArray(rel?.versionCodes) ? rel.versionCodes : [];
    for (const c of codes) {
      const n = parseInt(String(c || ""), 10);
      if (Number.isFinite(n) && n > best) best = n;
    }
  }
  if (best === 0 && statusSet) {
    return extractHighestVersionCodeFromTrack(trackData, null);
  }
  return best;
}

export function buildPlayTrackReleaseConfig({
  track,
  versionCode = 0,
  versionName = "",
  action = "rollout",
  rolloutPercent = 100,
  inAppUpdatePriority = 0,
  releaseNotes = [],
  existingTrackData = null
}) {
  const cleanTrack = String(track || "").trim().toLowerCase();
  if (!VALID_PLAY_TRACKS.includes(cleanTrack)) {
    throw new Error(`Invalid Google Play track '${track}'. Expected one of: ${VALID_PLAY_TRACKS.join(", ")}`);
  }

  const cleanAction = String(action || "rollout").trim().toLowerCase();
  if (!["rollout", "complete", "halt"].includes(cleanAction)) {
    throw new Error(`Invalid rollout action '${action}'. Expected rollout, complete, or halt.`);
  }

  const safePriority = Math.min(5, Math.max(0, Math.trunc(Number(inAppUpdatePriority || 0) || 0)));
  const parsedVersionCode = parseInt(String(versionCode || "0"), 10);
  const existingReleases = Array.isArray(existingTrackData?.releases) ? existingTrackData.releases : [];
  const normalizedNotes = Array.isArray(releaseNotes)
    ? releaseNotes.filter((n) => n && n.language && String(n.text || "").trim())
    : [];

  if (cleanAction === "halt") {
    const activeInProgress = existingReleases.find((r) => {
      if (String(r?.status || "").toLowerCase() !== "inprogress") return false;
      if (parsedVersionCode > 0) {
        return Array.isArray(r?.versionCodes) && r.versionCodes.map(String).includes(String(parsedVersionCode));
      }
      return true;
    }) || existingReleases.find((r) => String(r?.status || "").toLowerCase() === "inprogress");

    const haltCodes = Array.isArray(activeInProgress?.versionCodes) && activeInProgress.versionCodes.length > 0
      ? activeInProgress.versionCodes.map(String)
      : (parsedVersionCode > 0 ? [String(parsedVersionCode)] : []);

    if (haltCodes.length === 0) {
      throw new Error(`No active in-progress staged rollout found on track '${cleanTrack}' to halt.`);
    }

    const rawFraction = Number(activeInProgress?.userFraction);
    const preservedFraction = Number.isFinite(rawFraction) && rawFraction > 0 && rawFraction < 1
      ? Number(rawFraction.toFixed(4))
      : 0.1;

    const haltedRelease = {
      name: String(activeInProgress?.name || versionName || `1.${haltCodes[0]}`),
      versionCodes: haltCodes,
      status: "halted",
      userFraction: preservedFraction
    };
    const notesToKeep = normalizedNotes.length > 0
      ? normalizedNotes
      : (Array.isArray(activeInProgress?.releaseNotes) ? activeInProgress.releaseNotes : []);
    if (notesToKeep.length > 0) haltedRelease.releaseNotes = notesToKeep;
    if (Number.isInteger(activeInProgress?.inAppUpdatePriority)) {
      haltedRelease.inAppUpdatePriority = activeInProgress.inAppUpdatePriority;
    } else if (safePriority > 0) {
      haltedRelease.inAppUpdatePriority = safePriority;
    }

    return { track: cleanTrack, releases: [haltedRelease] };
  }

  if (cleanAction === "complete") {
    const activeStaged = existingReleases.find((r) => {
      const st = String(r?.status || "").toLowerCase();
      if (st !== "inprogress" && st !== "halted") return false;
      if (parsedVersionCode > 0) {
        return Array.isArray(r?.versionCodes) && r.versionCodes.map(String).includes(String(parsedVersionCode));
      }
      return true;
    }) || existingReleases.find((r) => {
      const st = String(r?.status || "").toLowerCase();
      return st === "inprogress" || st === "halted";
    });

    const targetCodes = parsedVersionCode > 0
      ? [String(parsedVersionCode)]
      : (Array.isArray(activeStaged?.versionCodes) ? activeStaged.versionCodes.map(String) : []);

    if (targetCodes.length === 0) {
      throw new Error(`Unable to determine versionCode to complete on track '${cleanTrack}'.`);
    }

    const completedRelease = {
      name: String(versionName || activeStaged?.name || `1.${targetCodes[0]}`),
      versionCodes: targetCodes,
      status: "completed",
      inAppUpdatePriority: safePriority
    };
    const notesToUse = normalizedNotes.length > 0
      ? normalizedNotes
      : (Array.isArray(activeStaged?.releaseNotes) ? activeStaged.releaseNotes : []);
    if (notesToUse.length > 0) completedRelease.releaseNotes = notesToUse;

    return { track: cleanTrack, releases: [completedRelease] };
  }

  if (!Number.isFinite(parsedVersionCode) || parsedVersionCode <= 0) {
    throw new Error(`A positive integer versionCode is required for rollout on track '${cleanTrack}'.`);
  }

  const numericPct = Number(rolloutPercent);
  const clampedPct = Number.isFinite(numericPct) ? Math.min(100, Math.max(1, numericPct)) : 100;
  const isCompleted = cleanTrack === "internal" || clampedPct >= 100;

  const release = {
    name: String(versionName || `1.${parsedVersionCode}`),
    versionCodes: [String(parsedVersionCode)],
    status: isCompleted ? "completed" : "inProgress",
    inAppUpdatePriority: safePriority
  };
  if (!isCompleted) {
    release.userFraction = Math.min(0.9999, Math.max(0.01, Number((clampedPct / 100).toFixed(4))));
  }
  if (normalizedNotes.length > 0) {
    release.releaseNotes = normalizedNotes;
  }

  return { track: cleanTrack, releases: [release] };
}

function loadServiceAccountFromEnv() {
  const inlineJson = String(process.env.PLAY_SERVICE_ACCOUNT_JSON || "").trim();
  if (inlineJson) {
    try {
      return JSON.parse(inlineJson);
    } catch (err) {
      throw new Error(`PLAY_SERVICE_ACCOUNT_JSON is not valid JSON: ${err.message}`);
    }
  }
  const filePath = String(
    process.env.GOOGLE_PLAY_SERVICE_ACCOUNT_PATH || process.env.GOOGLE_APPLICATION_CREDENTIALS || ""
  ).trim();
  if (filePath && fs.existsSync(filePath)) {
    return JSON.parse(fs.readFileSync(filePath, "utf8"));
  }
  return null;
}

async function getGooglePlayAccessToken(sa) {
  if (!sa?.client_email || !sa?.private_key) {
    throw new Error("Google Play service account JSON is missing client_email or private_key.");
  }
  const nowSec = Math.floor(Date.now() / 1000);
  const header = { alg: "RS256", typ: "JWT" };
  const claim = {
    iss: sa.client_email,
    scope: ANDROID_PUBLISHER_SCOPE,
    aud: sa.token_uri || "https://oauth2.googleapis.com/token",
    iat: nowSec,
    exp: nowSec + 3600
  };
  const unsignedJwt = `${base64UrlEncode(JSON.stringify(header))}.${base64UrlEncode(JSON.stringify(claim))}`;
  const signer = crypto.createSign("RSA-SHA256");
  signer.update(unsignedJwt);
  signer.end();
  const signature = base64UrlEncode(signer.sign(sa.private_key));
  const assertion = `${unsignedJwt}.${signature}`;

  const body = new URLSearchParams({
    grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
    assertion
  });
  const resp = await fetch(sa.token_uri || "https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body
  });
  if (!resp.ok) {
    const txt = await resp.text();
    throw new Error(`Google OAuth2 token exchange failed (${resp.status}): ${txt}`);
  }
  const tok = await resp.json();
  return tok.access_token;
}

async function playApiRequest(url, { method = "GET", token, contentType = "application/json", body = undefined } = {}) {
  const headers = { Authorization: `Bearer ${token}` };
  if (contentType) headers["Content-Type"] = contentType;
  const resp = await fetch(url, { method, headers, body });
  const text = await resp.text();
  let json = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    json = null;
  }
  if (!resp.ok) {
    const err = new Error(`Google Play API ${method} ${url} failed (${resp.status}): ${text}`);
    err.status = resp.status;
    err.responseBody = text;
    err.responseJson = json;
    throw err;
  }
  return json;
}

async function createEdit(packageName, token) {
  const res = await playApiRequest(`${API_BASE}/applications/${encodeURIComponent(packageName)}/edits`, {
    method: "POST",
    token,
    body: JSON.stringify({})
  });
  if (!res?.id) throw new Error("Google Play API returned an edit without an id.");
  return res.id;
}

async function deleteEditQuietly(packageName, editId, token) {
  try {
    await playApiRequest(`${API_BASE}/applications/${encodeURIComponent(packageName)}/edits/${encodeURIComponent(editId)}`, {
      method: "DELETE",
      token,
      contentType: null
    });
  } catch {
    // Ignore cleanup errors
  }
}

async function commitEditWithFallback(packageName, editId, token) {
  const baseUrl = `${API_BASE}/applications/${encodeURIComponent(packageName)}/edits/${encodeURIComponent(editId)}:commit`;
  try {
    return await playApiRequest(baseUrl, { method: "POST", token, contentType: null });
  } catch (err) {
    const msg = String(err.responseBody || err.message || "");
    if (err.status === 400 && /changesNotSentForReview/i.test(msg)) {
      console.warn("Retrying Google Play edit commit with changesNotSentForReview=true...");
      return await playApiRequest(`${baseUrl}?changesNotSentForReview=true`, {
        method: "POST",
        token,
        contentType: null
      });
    }
    throw err;
  }
}

async function updateTrackWithLocaleFallback(packageName, editId, trackPayload, token) {
  const url = `${API_BASE}/applications/${encodeURIComponent(packageName)}/edits/${encodeURIComponent(editId)}/tracks/${encodeURIComponent(trackPayload.track)}`;
  try {
    return await playApiRequest(url, {
      method: "PUT",
      token,
      body: JSON.stringify(trackPayload)
    });
  } catch (err) {
    const msg = String(err.responseBody || err.message || "");
    const rel = trackPayload.releases?.[0];
    if (err.status === 400 && rel?.releaseNotes?.length > 1 && /language|locale|release\s*notes/i.test(msg)) {
      console.warn("Google Play rejected one of the release-note locales; retrying with primary Arabic release note only...");
      const fallbackPayload = {
        ...trackPayload,
        releases: [{
          ...rel,
          releaseNotes: rel.releaseNotes.filter((n) => n.language === "ar").slice(0, 1)
        }]
      };
      return await playApiRequest(url, {
        method: "PUT",
        token,
        body: JSON.stringify(fallbackPayload)
      });
    }
    throw err;
  }
}

function readReleaseNotesFile(filePath) {
  if (!filePath || !fs.existsSync(filePath)) return [];
  try {
    const parsed = JSON.parse(fs.readFileSync(filePath, "utf8"));
    return buildPlayLocalizedReleaseNotes(parsed);
  } catch (err) {
    console.warn(`Warning: unable to read release notes from ${filePath}: ${err.message}`);
    return [];
  }
}

function parseCliArgs(argv) {
  const [command, ...rest] = argv;
  const opts = {};
  for (let i = 0; i < rest.length; i++) {
    const arg = rest[i];
    if (arg.startsWith("--")) {
      const key = arg.slice(2);
      const next = rest[i + 1];
      if (!next || next.startsWith("--")) {
        opts[key] = true;
      } else {
        opts[key] = next;
        i += 1;
      }
    }
  }
  return { command, opts };
}

async function runCli(argv) {
  const { command, opts } = parseCliArgs(argv);
  const packageName = String(opts.package || DEFAULT_PACKAGE_NAME).trim();

  if (!command || !["upload-internal", "resolve-version", "promote"].includes(command)) {
    console.error("Usage: node scripts/google_play_publisher.mjs <upload-internal|resolve-version|promote> [options]");
    process.exit(1);
  }

  const sa = loadServiceAccountFromEnv();
  if (!sa) {
    if (opts["allow-missing-credentials"]) {
      console.log("=======================================================================");
      console.log("Google Play Internal Testing auto-upload skipped (not yet configured).");
      console.log("To enable instant ~2-min Play Internal Testing on every push:");
      console.log("  1. Follow docs/GOOGLE_PLAY_DELIVERY_GUIDE.md");
      console.log("  2. Add GitHub Actions secret: PLAY_SERVICE_ACCOUNT_JSON");
      console.log("=======================================================================");
      return;
    }
    throw new Error(
      "Missing PLAY_SERVICE_ACCOUNT_JSON secret. Follow docs/GOOGLE_PLAY_DELIVERY_GUIDE.md to configure your Google Play Console Service Account."
    );
  }

  if (command === "resolve-version") {
    const requested = String(opts["version-code"] || "latest").trim();
    if (/^\d+$/.test(requested) && Number(requested) > 0) {
      console.log(requested);
      return;
    }
    const action = String(opts.action || "rollout").trim().toLowerCase();
    const sourceTrack = String(opts["source-track"] || "internal").trim().toLowerCase();
    const targetTrack = String(opts["target-track"] || "production").trim().toLowerCase();
    const inspectTrack = (action === "halt" || action === "complete") ? targetTrack : sourceTrack;
    const preferredStatuses = action === "halt"
      ? ["inProgress"]
      : (action === "complete" ? ["inProgress", "halted"] : null);

    const token = await getGooglePlayAccessToken(sa);
    const editId = await createEdit(packageName, token);
    try {
      const trackData = await playApiRequest(
        `${API_BASE}/applications/${encodeURIComponent(packageName)}/edits/${encodeURIComponent(editId)}/tracks/${encodeURIComponent(inspectTrack)}`,
        { method: "GET", token, contentType: null }
      );
      const resolved = extractHighestVersionCodeFromTrack(trackData, preferredStatuses);
      if (resolved <= 0) {
        throw new Error(`No versionCode found on Google Play track '${inspectTrack}'.`);
      }
      console.log(String(resolved));
    } finally {
      await deleteEditQuietly(packageName, editId, token);
    }
    return;
  }

  if (command === "upload-internal") {
    const aabPath = String(opts.aab || "Dawai.aab");
    if (!fs.existsSync(aabPath)) {
      throw new Error(`App Bundle file not found: ${aabPath}`);
    }
    const mappingPath = String(opts.mapping || "");
    const releaseNotes = readReleaseNotesFile(opts["release-notes"]);
    const priority = Number(opts.priority || 0);

    const token = await getGooglePlayAccessToken(sa);
    const editId = await createEdit(packageName, token);
    try {
      console.log(`Uploading App Bundle (${aabPath}) to Google Play (${packageName})...`);
      const aabBuffer = fs.readFileSync(aabPath);
      const uploaded = await playApiRequest(
        `${UPLOAD_BASE}/applications/${encodeURIComponent(packageName)}/edits/${encodeURIComponent(editId)}/bundles?uploadType=media`,
        {
          method: "POST",
          token,
          contentType: "application/octet-stream",
          body: aabBuffer
        }
      );
      const uploadedVersionCode = Number(uploaded?.versionCode || opts["version-code"] || 0);
      if (uploadedVersionCode <= 0) {
        throw new Error("Google Play bundle upload did not return a valid versionCode.");
      }
      console.log(`Uploaded AAB versionCode=${uploadedVersionCode} (sha256=${uploaded?.sha256 || "n/a"}).`);

      if (mappingPath && fs.existsSync(mappingPath) && fs.statSync(mappingPath).size > 0) {
        console.log(`Uploading R8 deobfuscation mapping (${mappingPath}) for versionCode=${uploadedVersionCode}...`);
        const mappingBuffer = fs.readFileSync(mappingPath);
        await playApiRequest(
          `${UPLOAD_BASE}/applications/${encodeURIComponent(packageName)}/edits/${encodeURIComponent(editId)}/apks/${uploadedVersionCode}/deobfuscationFiles/proguard?uploadType=media`,
          {
            method: "POST",
            token,
            contentType: "application/octet-stream",
            body: mappingBuffer
          }
        );
        console.log("R8 mapping.txt uploaded for automatic Play Console crash/ANR symbolication.");
      }

      const trackPayload = buildPlayTrackReleaseConfig({
        track: "internal",
        versionCode: uploadedVersionCode,
        versionName: `1.${uploadedVersionCode}`,
        action: "rollout",
        rolloutPercent: 100,
        inAppUpdatePriority: priority,
        releaseNotes
      });
      await updateTrackWithLocaleFallback(packageName, editId, trackPayload, token);
      await commitEditWithFallback(packageName, editId, token);
      console.log(`Published v1.${uploadedVersionCode} (versionCode=${uploadedVersionCode}) to Google Play 'internal' track.`);
    } catch (err) {
      await deleteEditQuietly(packageName, editId, token);
      throw err;
    }
    return;
  }

  if (command === "promote") {
    const targetTrack = String(opts["target-track"] || "production").trim().toLowerCase();
    const action = String(opts.action || "rollout").trim().toLowerCase();
    const versionCode = parseInt(String(opts["version-code"] || "0"), 10);
    const rolloutPercent = Number(opts["rollout-percent"] || 100);
    const priority = Number(opts.priority || 2);
    const releaseNotes = readReleaseNotesFile(opts["release-notes"]);

    const token = await getGooglePlayAccessToken(sa);
    const editId = await createEdit(packageName, token);
    try {
      let existingTrackData = null;
      try {
        existingTrackData = await playApiRequest(
          `${API_BASE}/applications/${encodeURIComponent(packageName)}/edits/${encodeURIComponent(editId)}/tracks/${encodeURIComponent(targetTrack)}`,
          { method: "GET", token, contentType: null }
        );
      } catch (readErr) {
        if (readErr.status !== 404) throw readErr;
      }

      const trackPayload = buildPlayTrackReleaseConfig({
        track: targetTrack,
        versionCode,
        versionName: versionCode > 0 ? `1.${versionCode}` : "",
        action,
        rolloutPercent,
        inAppUpdatePriority: priority,
        releaseNotes,
        existingTrackData
      });
      const updated = await updateTrackWithLocaleFallback(packageName, editId, trackPayload, token);
      await commitEditWithFallback(packageName, editId, token);
      const rel = updated?.releases?.[0] || trackPayload.releases[0];
      const fracLabel = rel.userFraction ? `${Math.round(rel.userFraction * 100)}%` : "100%";
      console.log(
        `Google Play '${targetTrack}' updated: versionCodes=[${(rel.versionCodes || []).join(",")}] status=${rel.status} rollout=${fracLabel} priority=${rel.inAppUpdatePriority ?? 0}`
      );
    } catch (err) {
      await deleteEditQuietly(packageName, editId, token);
      throw err;
    }
  }
}

const isDirectCli = process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url);
if (isDirectCli) {
  runCli(process.argv.slice(2)).catch((err) => {
    console.error(`Google Play Publisher Error: ${err.message}`);
    process.exit(1);
  });
}
