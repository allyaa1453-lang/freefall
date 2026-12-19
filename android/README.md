# Freefall Voice for Android

Bağımsız Android sesli sohbet uyarlaması. Kaynak Freefall projesi MIT lisanslıdır. Bu istemci masaüstü ajanının ekran izleme ve başka uygulamaları kontrol etme özelliklerini içermez.

## Kullanım

1. APK'yı Android 8.0 veya üzeri bir cihaza kurun.
2. Ayarlar'da OpenAI API anahtarını ve erişiminiz olan modelin adını girin.
3. Mesaj yazın veya Mikrofonla konuş düğmesiyle cihazın konuşma tanıma hizmetini kullanın. Tanınan metni Gönder ile iletin.
4. İsterseniz Ayarlar'dan sesli yanıtı açın. Sesli giriş ve okuma cihazdaki konuşma hizmetlerine bağlıdır.

API anahtarı yalnızca açık uygulama oturumunda tutulur. Mesajlar OpenAI API'ye gönderilir ve API kullanımı ücret doğurabilir. Sohbet geçmişi uygulama kapandığında saklanmaz.

## Derleme

Android Studio ile bu dizini açın. JDK 17, Android SDK 35 ve Gradle 8.9 kullanın. `app` modülünün debug APK'sını oluşturun.

Alternatif olarak Android SDK 35 ve build-tools 35.0.0 kurulu bir Linux ortamında `ANDROID_HOME=/path/to/sdk ./build-apk.sh` çalıştırın. Çıktı `build-cli/Freefall-Voice.apk` olur. Komut satırı derlemesi kendi debug imza anahtarını oluşturur. Aynı uygulamayı güncelleyebilmek için aynı imza anahtarını kullanmanız gerekir.

APK Java/Dex tabanlıdır ve yerel ABI kitaplığı içermez. 32 bit ARM ve Android 9 için hedeflenmiştir. Gerçek cihazda test edilmemiştir.
