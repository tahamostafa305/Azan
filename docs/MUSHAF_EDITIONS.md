# Mushaf Editions & External Pack Guide

> **Status in v4.0.1:** Mushaf edition packs are **not shipped in 4.0.1** (hidden in the UI behind `MUSHAF_EDITIONS_ENABLED = false` in `FullScreenMushafScreen.kt`). The app always renders the **Madina Mushaf (Hafs)** (`madina_hafs`, 604 pages) — served from the Play Asset Pack in Play builds, or downloaded and cached locally on first view in standalone APK builds.
>
> Enabling multiple Mushaf editions requires two prerequisites:
> 1. A published `mushaf-editions` GitHub release containing `manifest.json` plus the per-edition page sets (`tajweed_colored`, `indo_pak`, `warsh`).
> 2. Reader rendering wired to load pages from the active installed edition pack with a safe fallback to Madina Hafs.

## Planned Editions & Infrastructure

The underlying pack manager (`MushafEditionPackManager`) and picker UI (`MushafEditionPickerSheet`) remain in the codebase for future activation once the release assets and reader rendering support are in place:

| Edition ID | Enum | Status | Notes |
| --- | --- | --- | --- |
| `madina_hafs` | `MushafEdition.MADINA_HAFS` | **Bundled** (`isBundled = true`) | Always ready offline; default fallback |
| `tajweed_colored` | `MushafEdition.TAJWEED_COLORED` | External pack | Tajweed color-coded Mushaf pages |
| `indo_pak` | `MushafEdition.INDO_PAK` | External pack | 15-line IndoPak script pages |
| `warsh` | `MushafEdition.WARSH` | External pack | Warsh 'an Nafi' narration pages |

External packs are stored in app-private storage under:
`filesDir/mushaf_editions/{editionId}/`

Active edition selection is persisted in `SharedPreferences("taha_mushaf_edition")`. If an external pack is not installed or the manifest is unreachable/empty, the app gracefully keeps `madina_hafs` active.

## Manifest JSON Schema

Default manifest URL:
`https://github.com/tahamostafa305/Azan/releases/download/mushaf-editions/manifest.json`

```json
{
  "version": 1,
  "editions": [
    {
      "editionId": "tajweed_colored",
      "nameAr": "مصحف التجويد الملون",
      "nameEn": "Tajweed Colored Mushaf",
      "downloadUrl": "https://github.com/tahamostafa305/Azan/releases/download/mushaf-editions/tajweed_colored_pack.zip",
      "sizeBytes": 125829120,
      "sha256": "<64-char lowercase hex SHA-256>",
      "pageCount": 604
    },
    {
      "editionId": "indo_pak",
      "nameAr": "مصحف الهند وباكستان (15 سطراً)",
      "nameEn": "IndoPak Mushaf (15 lines)",
      "downloadUrl": "https://github.com/tahamostafa305/Azan/releases/download/mushaf-editions/indo_pak_pack.zip",
      "sizeBytes": 118489088,
      "sha256": "<64-char lowercase hex SHA-256>",
      "pageCount": 604
    },
    {
      "editionId": "warsh",
      "nameAr": "مصحف برواية ورش عن نافع",
      "nameEn": "Warsh 'an Nafi' Mushaf",
      "downloadUrl": "https://github.com/tahamostafa305/Azan/releases/download/mushaf-editions/warsh_pack.zip",
      "sizeBytes": 112197632,
      "sha256": "<64-char lowercase hex SHA-256>",
      "pageCount": 604
    }
  ]
}
```

### Field Rules
- `editionId`: Must match `tajweed_colored`, `indo_pak`, or `warsh`.
- `downloadUrl`: Direct HTTPS URL to the archive file (redirects are followed).
- `sha256`: Required 64-character SHA-256 hex digest of the exact archive file.
- `sizeBytes`: Exact byte size of the archive for progress reporting and UI display.
- `pageCount`: Number of pages in the pack (defaults to `604`).

## SHA-256 Verification

`MushafEditionPackManager` downloads each archive to a `.tmp` file inside `filesDir/mushaf_editions/{editionId}/`, computes its SHA-256 digest via `MessageDigest.getInstance("SHA-256")`, and compares it case-insensitively with `sha256` from the manifest.
- On match: the `.tmp` file is promoted atomically to `{editionId}_pack.zip`.
- On mismatch: the `.tmp` file is deleted immediately and `Result.failure` is returned.

## Publishing Licensed Packs to GitHub Releases

Only publish page packs for which you hold redistribution rights or an open license (with attribution included inside the archive).

1. Prepare each verified 604-page archive (`tajweed_colored_pack.zip`, `indo_pak_pack.zip`, `warsh_pack.zip`).
2. Compute exact byte sizes and SHA-256 hashes:
   - Linux/macOS: `sha256sum *_pack.zip` and `stat -c%s *_pack.zip`
   - Windows PowerShell: `Get-FileHash *_pack.zip -Algorithm SHA256`
3. Create `manifest.json` using the schema above with the real release asset URLs and hashes.
4. Create and publish the GitHub release tagged `mushaf-editions`:
   ```bash
   gh release create mushaf-editions \
     manifest.json \
     tajweed_colored_pack.zip \
     indo_pak_pack.zip \
     warsh_pack.zip \
     --title "Mushaf Edition Packs" \
     --notes "Licensed external Mushaf page packs with SHA-256 verification."
   ```
