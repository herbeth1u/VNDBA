# App icon

Purpose: keep the reference images of the app icon and the 512 by 512 store image for the F-Droid listing (lot L16). Nothing in this folder is in the APK.

## Files
| File | What it is |
|---|---|
| `vndba_icon_apercus.png` | The reference of the icon: launcher shapes, themed icons, real sizes, home screens. The icon in the app must look like it |
| `ic_launcher_playstore_512.png` | The store image of the icon, 512 by 512 px, opaque |

## Licence
The owner holds the rights on the icon (owner, 2026-12-31).

Open: is the icon under the licence of the repository, GPL-3.0-only? To answer before the F-Droid release.

## How the app uses the icon
- `mipmap-anydpi/ic_launcher.xml` and `ic_launcher_round.xml`, in `app/src/main/res`, reference the three layers `@drawable/ic_launcher_{background,foreground,monochrome}`.
- The foreground and the monochrome layer are the files of the owner, unchanged: `drawable-nodpi/ic_launcher_{foreground,monochrome}.png`, 432 by 432 px (108 dp at xxxhdpi). Do not crop, scale or centre them again: the drawing touches the right edge of the visible 72 dp on purpose.
- The monochrome layer (Android 13 themed icons) stores its tones in the alpha channel, because a launcher replaces its colours.
- The background is one colour, `@color/ic_launcher_background` (`#FFF0D6`), drawn by the vector `drawable/ic_launcher_background.xml`. It is a vector and not the colour itself because the welcome screen loads the layer with `painterResource`, which does not accept a colour resource.

## For lot L16
The store image is `ic_launcher_playstore_512.png`. The listing path and metadata are in [fdroid](../../process/fdroid.md).
