# Ultron Mobile (standalone Android app)

Voice assistant for Android. Tap the red orb, speak, get a spoken answer.
Brain: NVIDIA Nemotron (free key) with OpenRouter `:free` fallback. Keys are stored only on your phone.

## Build the APK

### Option A: Android Studio
1. Install Android Studio. File > Open > select this folder. Let Gradle sync.
2. Build > Build Bundle(s) / APK(s) > Build APK(s).
3. APK: app/build/outputs/apk/debug/app-debug.apk. Copy it to your phone and install it
   (allow "install unknown apps" when asked).

### Option B: GitHub (no install needed)
1. Create a new GitHub repo and upload everything in this folder (keep the .github folder).
2. Go to Actions > "Build APK" > Run workflow.
3. When it finishes, download "ultron-debug-apk" from the run page, unzip, install app-debug.apk.

## First launch
Settings > paste your NVIDIA key (build.nvidia.com) and/or OpenRouter key (openrouter.ai) > Save.
If a model name stops working, change it in Settings to any free model from the provider.
