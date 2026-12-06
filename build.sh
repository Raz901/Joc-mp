set -e
test -f repo/assets/cards/heart_1.png || bash repo/art.sh
mkdir -p repo/res/drawable
base64 -d repo/icon.b64 > repo/res/drawable/icon.png
java -jar ecj*jar -source 1.6 -target 1.6 -cp android-4*.jar -d classes repo/Main.java
java -cp dx*jar com.android.dx.command.Main --dex --output=classes.dex classes
./aapt2 compile --dir repo/res -o res.zip
./aapt2 link -I android-4*.jar --manifest repo/AndroidManifest.xml -A repo/assets -o app.apk res.zip
python -c "import zipfile;zipfile.ZipFile('app.apk','a').write('classes.dex')"
java -jar ecj*jar -17 -cp apksig*.jar -d . repo/Sign.java
PASS=$(cat pass) java -cp '.:apksig-8.5.2.jar' Sign
