# Third-party notices

The bundled nylon-guitar OGG recordings are from the user-provided `meta-open-sound-meta-nylon-guitar-ogg.zip` archive and the matching public collection at https://github.com/facebookincubator/Meta-open-sound/tree/main/systems/instruments/meta-nylon-guitar.

The collection's `LICENSE` file identifies the recordings as CC0 1.0 Universal. The full license text is included at `app/src/main/assets/guitar/ASSET-LICENSE-CC0-1.0.txt`.

This notice applies to the audio recordings only; it does not place the app source code under CC0.


For Android playback, the build pipeline creates 32 kHz mono OGG derivatives capped at 9 seconds and applies a fixed +7 dB gain before packaging. The original source samples remain unchanged in the repository.
