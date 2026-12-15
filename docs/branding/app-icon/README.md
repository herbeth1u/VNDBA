# App icon originals

Purpose: keep the original artwork of the app icon, so that lot L16 can produce the 512 by 512 store image for the F-Droid listing without asking for the files again.

## Files
| File | What it is |
|---|---|
| `icon-foreground-1024.png` | The foreground, 1024 by 1024 px, with a transparent background |
| `icon-background-1024.jpg` | The background, 1024 by 1024 px, an opaque gradient |

## Licence
The icon is licensed under the same licence as the rest of the repository, GPL-3.0-only (owner, 2026-12-15). The owner holds the rights.

## How the app uses them
- `app/src/main/res/drawable-nodpi/ic_launcher_{background,foreground,monochrome}.png`, 432 by 432 px (108 dp at xxxhdpi), referenced by `mipmap-anydpi/ic_launcher.xml` and `ic_launcher_round.xml`.
- The foreground is cropped to its visible pixels and scaled so that its larger side is 66 dp of the 108 dp canvas (the adaptive icon safe zone), then centred. The background is scaled to the whole canvas.
- The monochrome layer (Android 13 themed icons) is derived from the scaled foreground: pixels darker than a luminance of 125 are kept, pixels lighter than 165 are removed, with a linear ramp between. The face, the bow, the lettering and the petals become holes.

## For lot L16
The 512 by 512 store image: composite the background and the foreground at 1024 px (the foreground fitted as above, or full size if the listing allows it), then scale to 512 by 512 px. The listing path and metadata are in [fdroid](../../process/fdroid.md).