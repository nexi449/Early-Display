import { readFile } from "node:fs/promises";
import { basename } from "node:path";

const modrinthToken = process.env.MODRINTH_TOKEN;
const curseForgeToken = process.env.CURSEFORGE_TOKEN;
const checkOnly = process.argv.includes("--check-only");

if (!modrinthToken || !curseForgeToken) {
  throw new Error("Both publishing tokens must be configured as repository secrets.");
}

const releaseNotes = await readFile("CHANGELOG-0.1.8.md", "utf8");
const targets = [
  {
    file: "build/libs/early-display-mc1.21.x-0.1.8.jar",
    label: "Minecraft 1.21.x",
    modrinthVersions: [
      "1.21.1", "1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6",
      "1.21.7", "1.21.8", "1.21.9", "1.21.10", "1.21.11"
    ],
    curseForgeVersions: [
      "Client", "Fabric", "1.21.1", "1.21.2", "1.21.3", "1.21.4",
      "1.21.5", "1.21.6", "1.21.7", "1.21.8", "1.21.9", "1.21.10", "1.21.11"
    ]
  },
  {
    file: "build/libs/early-display-mc26.x-0.1.8.jar",
    label: "Minecraft 26.x",
    modrinthVersions: [
      "26.1", "26.1.1", "26.1.2", "26.2", "26.3", "26.4", "26.4.1"
    ],
    curseForgeVersions: [
      "Client", "Fabric", "26.1", "26.2", "26.3", "26.4", "26.4.1"
    ]
  }
];

const checkResponse = async (response, operation) => {
  if (!response.ok) {
    const details = await response.text();
    throw new Error(`${operation} failed (${response.status}): ${details}`);
  }
  return response;
};

const [modrinthUserResponse, modrinthTagsResponse, curseForgeVersionsResponse] =
  await Promise.all([
    fetch("https://api.modrinth.com/v2/user", {
      headers: { Authorization: modrinthToken }
    }),
    fetch("https://api.modrinth.com/v2/tag/game_version"),
    fetch("https://minecraft.curseforge.com/api/game/versions", {
      headers: { "X-Api-Token": curseForgeToken }
    })
  ]);

await checkResponse(modrinthUserResponse, "Modrinth authentication");
await checkResponse(modrinthTagsResponse, "Modrinth game-version lookup");
await checkResponse(curseForgeVersionsResponse, "CurseForge authentication and game-version lookup");

const modrinthTags = await modrinthTagsResponse.json();
const curseForgeVersions = await curseForgeVersionsResponse.json();
const requiredModrinthVersions = new Set(targets.flatMap(target => target.modrinthVersions));
const requiredCurseForgeVersions = new Set(targets.flatMap(target => target.curseForgeVersions));
const missingModrinthVersions = [...requiredModrinthVersions].filter(
  version => !modrinthTags.some(tag => tag.version === version)
);
const missingCurseForgeVersions = [...requiredCurseForgeVersions].filter(
  version => !curseForgeVersions.some(tag => tag.name === version)
);

if (missingModrinthVersions.length || missingCurseForgeVersions.length) {
  throw new Error([
    missingModrinthVersions.length
      ? `Missing Modrinth game versions: ${missingModrinthVersions.join(", ")}`
      : "",
    missingCurseForgeVersions.length
      ? `Missing CurseForge game versions: ${missingCurseForgeVersions.join(", ")}`
      : ""
  ].filter(Boolean).join("\n"));
}

for (const target of targets) {
  await readFile(target.file);
}

console.log("Preflight passed for both JARs, both tokens, and all game-version tags.");

if (checkOnly) {
  process.exit(0);
}

const uploadModrinth = async target => {
  const form = new FormData();
  const metadata = {
    name: `Early Display 0.1.8 - ${target.label}`,
    version_number: "0.1.8",
    changelog: releaseNotes,
    dependencies: [{ project_id: "P7dR8mSH", dependency_type: "required" }],
    game_versions: target.modrinthVersions,
    version_type: "release",
    loaders: ["fabric"],
    environment: "client_only",
    project_id: "E1TRlPoq",
    file_parts: ["file"],
    primary_file: "file"
  };

  form.set("data", JSON.stringify(metadata));
  form.set(
    "file",
    new Blob([await readFile(target.file)], { type: "application/java-archive" }),
    basename(target.file)
  );

  const response = await fetch("https://api.modrinth.com/v2/version", {
    method: "POST",
    headers: { Authorization: modrinthToken },
    body: form
  });
  await checkResponse(response, `Modrinth upload for ${target.label}`);
  console.log(`Published ${target.file} to Modrinth.`);
};

const uploadCurseForge = async target => {
  const form = new FormData();
  const metadata = {
    changelog: releaseNotes,
    changelogType: "markdown",
    displayName: `Early Display 0.1.8 - ${target.label}`,
    gameVersionNames: target.curseForgeVersions,
    releaseType: "release"
  };

  form.set("metadata", JSON.stringify(metadata));
  form.set(
    "file",
    new Blob([await readFile(target.file)], { type: "application/java-archive" }),
    basename(target.file)
  );

  const response = await fetch(
    "https://minecraft.curseforge.com/api/projects/1803973/upload-file",
    {
      method: "POST",
      headers: { "X-Api-Token": curseForgeToken },
      body: form
    }
  );
  await checkResponse(response, `CurseForge upload for ${target.label}`);
  console.log(`Published ${target.file} to CurseForge.`);
};

for (const target of targets) {
  await uploadModrinth(target);
}

for (const target of targets) {
  await uploadCurseForge(target);
}
