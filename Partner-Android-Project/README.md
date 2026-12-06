# Partner - Voice Phone Assistant (Android)

## APK kaise banaye (Android Studio ke bina)
1. github.com par free account banao -> New repository (naam: partner).
2. Is zip ko extract karo, andar ki saari files repo me "Upload files" se daalo
   (.github folder bhi - hidden folder hai, dhyan se upload karna).
3. Repo me Actions tab -> "Build APK" chalne do (5-8 min).
4. Run complete hone par neeche Artifacts me "Partner-APK" download karo, zip kholo, app-debug.apk phone me install karo.

## Phone me setup
1. App kholo -> Claude API key daalo (console.anthropic.com se) -> Save.
2. Accessibility button -> Partner ON karo.
3. Battery button -> Partner ko Unrestricted karo.
4. START dabao. Ab bolo: "Partner, WhatsApp kholo".

## Dhyan
- Sirf personal use ke liye. API key phone me hi save hoti hai, kisi ko share mat karo.
- Banking/OTP/password wale kaam app jaan-boojhkar nahi karta.
- Har command par Claude API ka kharcha lagta hai.
