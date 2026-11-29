# CineMax - Android TV + Mobile Streaming App

HBO Max-inspired UI, ExoPlayer (Media3) player, TMDB metadata, Vidly stream extraction.

## Build
- GitHub Actions builds APK automatically on push.
- Or open in Android Studio and run.

## Structure
- `app/src/main/java/com/cinemax/app/` - Kotlin sources
- `.github/workflows/build.yml` - CI build

## Notes
- Requires internet for TMDB + Vidly.
- No backend/accounts. Local usage only.