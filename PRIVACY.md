# Privacy

Mawja is an Android radio and podcast app by Eyad Mohammed. It has no account, does not collect
data about how you use it, and sends nothing to a server of ours, because we do not run one. This
policy says what stays on your device and which servers the app talks to, and why.

The same policy, Arabic first with this English text below it, is published at
<https://eyadmkv.vercel.app/mawja/privacy>, which is the page the app's Settings opens. If the two
ever disagree, the published page is the one that applies; they are meant to be identical.

Effective 21 December 2026.

## What the app does not collect

- No accounts: no email, no password, no phone number, no profile.
- No usage analytics, no crash reports, no advertising identifiers, no device fingerprint.
- No ads, no in-app purchases, and no selling or sharing of data with third parties for marketing.
- No location, contacts, camera, microphone or file access, and no permission for any of them.

## What stays on your device

Mawja stores your favourites and their order, the stations you added yourself, the podcasts you
follow, episodes you downloaded as files, your listening position, and your settings such as theme,
sleep timer and downloading over Wi-Fi only. This data does not leave your phone, and we never see
it.

**Android backup.** The app allows Android's system backup to copy its data to your Google account
if backup is enabled on your device. That happens between you and Google under your own settings,
not through us.

## The servers the app talks to

There is no Mawja server. What exists is a set of public services that supply the content itself.
Each of them receives your IP address and the usual request information:

- **The Radio Browser directory** (`all.api.radio-browser.info` and mirrors such as `de1`, `de2`,
  `nl1`). The station list, search and filters come from it. It receives your search terms and the
  station identifier, and when a station starts playing the app tells it, because that is how the
  directory counts plays per station.
- **The station's stream and logo hosts.** The audio comes from the server that broadcasts the
  station, and the logo from wherever the directory lists it. That server receives your IP address
  and your request for the station.
- **Apple's podcast directory** (`itunes.apple.com`). Podcast search, the charts and the lookup of a
  show's episodes go through it, and it receives your search terms and the podcast identifiers you
  open.
- **The podcast feed and episode hosts.** Opening a podcast or downloading an episode sends a
  request to the publisher's feed or episode host, which receives your IP address and your request.
- **Dailymotion.** The National Media Authority's stations are carried as Dailymotion live videos.
  The app reads the player configuration from `dailymotion.com`, plays the audio from Dailymotion's
  network, and takes the live frame on the player screen from there. Dailymotion receives your IP
  address and your request for the stream.
- **GitHub.** In the build downloaded from the releases page, the app checks the latest release at
  `api.github.com/repos/eyadmkv/mawja` with a request that identifies itself as `Mawja-Update`, at
  most once a day; a downloaded update comes from GitHub's release asset hosts. The build for
  Huawei AppGallery and Samsung Galaxy Store has no updater and makes no such request.

Any internet request reveals your IP address and normal network information to the provider. Those
providers may keep operational or security logs under their own policies. We cannot control that,
and we add nothing to it.

## Why these connections happen

Each connection above serves something you asked for: showing stations, playing audio, searching
podcasts, downloading an episode, or checking for an update. None of them is for analytics,
tracking or advertising.

## How long anything is kept

What is on your device stays until you delete it: a downloaded episode until you remove it from
Downloads, and your favourites and settings until you clear the app's data or uninstall it. A
downloaded update stays in the app's cache until it is installed or replaced. We keep nothing on
servers, because we have no servers. The providers listed above keep their own logs under their own
policies, on their own timelines, not ours.

## How to delete your data

- To delete an episode, remove it from the Downloads screen in the app.
- To delete everything the app stored, clear the app's data in Android settings, or uninstall the
  app. That removes favourites, added stations, subscriptions, downloads and settings from the
  phone.
- There is no account to delete and no data of yours on a server of ours to remove.
- If Android backup copied the app's data to your account, that copy is removed through Google's
  own tools, not from inside the app.

For a deletion request or any question about your data, write to the address at the end of this
policy.

## Permissions

- Internet and network state: to fetch stations, podcasts and streams.
- Background media service and wake lock: so playback continues with the screen off.
- Notifications: for the media player controls.
- Install packages: in the build downloaded from the releases page, to install an update you
  downloaded; Android asks you again before installing it. The store build does not ask for this
  permission and has no updater.
- No permission for location, contacts, camera, microphone or shared storage.

## Your rights

All your data is on your device, so you can view, change and delete it in the app yourself. We do
not process your personal data on our servers, so there is no record of ours to give you a copy of
or correct. You can withdraw any permission in Android settings at any time, and the app keeps
working without what that permission provided. You may complain to your local data protection
authority where that right applies; we would rather hear from you first.

## Changes and contact

This policy is updated when the app's data practices change, and the date at the top identifies its
version. Check it when the app updates.

Privacy contact: **jackgawe2@gmail.com**. Include Mawja and the nature of your request, and do not
send passwords or credentials.

---

# الخصوصية

موجة تطبيق راديو وبودكاست للأندرويد من تطوير إياد محمد. لا يحتاج التطبيق إلى حساب، ولا يجمع بيانات
عن طريقة استخدامك، ولا يرسل شيئًا إلى خادم لنا، لأننا لا نشغّل خادمًا. تشرح هذه السياسة ما يبقى على
جهازك، وأي خوادم يتصل بها التطبيق ولماذا.

السياسة نفسها منشورة بالعربية أولًا ثم الإنجليزية على
<https://eyadmkv.vercel.app/mawja/privacy>، وهي الصفحة التي يفتحها زر الإعدادات في التطبيق. وإذا
اختلف النصّان يومًا، فالمعمول به هو المنشور على الصفحة؛ والغرض أن يبقيا متطابقين.

سارية من ٢١ ديسمبر ٢٠٢٦.

## ما لا يجمعه التطبيق

- لا حسابات: لا بريد إلكتروني، ولا كلمة مرور، ولا رقم هاتف، ولا ملف شخصي.
- لا تحليلات استخدام، ولا تقارير أعطال، ولا معرّفات إعلانية، ولا بصمة جهاز.
- لا إعلانات، ولا مشتريات داخل التطبيق، ولا بيع بيانات أو مشاركة مع أطراف ثالثة لأغراض تسويقية.
- لا يطلب الموقع أو جهات الاتصال أو الكاميرا أو الميكروفون أو ملفات الجهاز، وليس لديه إذن لأي منها.

## ما يبقى على جهازك

يحفظ موجة داخل مساحة تخزين التطبيق: المفضلة وترتيبها، والمحطات التي أضفتها بنفسك، والبودكاست التي
تتابعها، والحلقات التي نزّلتها كملفات، وموضع الاستماع، وإعداداتك مثل السمة ومؤقت النوم والتنزيل على
الواي فاي فقط. هذه البيانات لا تخرج من هاتفك، ولا نراها.

**نسخ أندرويد الاحتياطي.** التطبيق يسمح لنسخ أندرويد الاحتياطي بنسخ بياناته إلى حساب Google إن كان
النسخ الاحتياطي مفعّلًا على جهازك. يحدث ذلك بينك وبين Google وفق إعداداتك، لا عبرنا.

## الخوادم التي يتصل بها التطبيق

لا يوجد خادم لموجة. ما يوجد هو اتصالات بخدمات عامة تقدّم المحتوى نفسه، وكل واحد منها يتلقى عنوان IP
الخاص بك ومعلومات الطلب المعتادة:

- **دليل Radio Browser** (`all.api.radio-browser.info` وأسماء مثل `de1` و`de2` و`nl1`). قائمة
  المحطات والبحث والتصفية تأتي منه. يتلقى كلمة البحث ومعرّف المحطة، وعند بدء تشغيل محطة يخبره
  التطبيق بذلك، لأن الدليل هو ما يحسب عدد مرات الاستماع لكل محطة.
- **خادم البث وشعار المحطة.** الصوت يأتي من الخادم الذي يبث المحطة، والشعار من حيث ينشره الدليل.
  يتلقى ذلك الخادم عنوان IP وطلبك للمحطة.
- **دليل Apple للبودكاست** (`itunes.apple.com`). البحث عن البودكاست وقوائم الأكثر استماعًا والبحث
  عن حلقات بودكاست معيّن تتم عبره، ويتلقى كلمات بحثك ومعرّفات البودكاست التي تفتحها.
- **ملف البودكاست وخادم الحلقات.** عند فتح بودكاست أو تنزيل حلقة، يتلقى ناشر البودكاست أو مستضيف
  ملفه عنوان IP وطلبك للحلقة.
- **Dailymotion.** محطات الهيئة الوطنية للإعلام تُبث كفيديو مباشر على Dailymotion. يقرأ التطبيق
  إعدادات المشغّل من `dailymotion.com`، ثم يبث الصوت من شبكة Dailymotion، ويأخذ صورة الإطار المباشر
  من هناك. تتلقى Dailymotion عنوان IP وطلب البث.
- **GitHub.** في النسخة المنزّلة من صفحة الإصدارات، يتحقق التطبيق من آخر إصدار على
  `api.github.com/repos/eyadmkv/mawja` بطلب يحمل اسم `Mawja-Update`، مرة واحدة في اليوم على الأكثر،
  وأي تحديث تنزّله يأتي من خوادم إصدارات GitHub. نسخة متاجر هواوي وسامسونج بلا محدّث ولا ترسل هذا
  الطلب.

أي اتصال بالإنترنت يكشف عنوان IP ومعلومات الشبكة المعتادة لمزوّد الخدمة، وقد تحتفظ هذه الجهات
بسجلات تشغيلية أو أمنية وفق سياساتها. لا نستطيع التحكم في ذلك، ولا نضيف إليه شيئًا من عندنا.

## لماذا تُستخدم هذه الاتصالات

كل اتصال أعلاه يخدم وظيفة تطلبها أنت: عرض المحطات، أو تشغيل الصوت، أو البحث عن بودكاست، أو تنزيل
حلقة، أو التحقق من وجود تحديث. لا شيء منها لأغراض التحليل أو التتبع أو الإعلان.

## مدة الاحتفاظ

ما على جهازك يبقى حتى تحذفه: الحلقة المنزّلة تبقى حتى تحذفها من التنزيلات، والمفضلة والإعدادات تبقى
حتى تمسح بيانات التطبيق أو تزيله. وملف التحديث المنزّل يبقى في ذاكرة التطبيق المؤقتة حتى يُثبّت أو
يُستبدل. لا نحتفظ بشيء على خوادمنا، لأنه لا توجد خوادم لنا. والجهات المذكورة فوق تحتفظ بسجلاتها وفق
سياساتها، ومددها عندها لا عندنا.

## كيف تحذف بياناتك

- لحذف حلقة، احذفها من شاشة التنزيلات داخل التطبيق.
- لحذف كل ما حفظه التطبيق، امسح بيانات التطبيق من إعدادات أندرويد، أو أزل التطبيق. يزيل ذلك
  المفضلة والمحطات المضافة والاشتراكات والتنزيلات والإعدادات من الهاتف.
- لا يوجد حساب لتحذفه، ولا بيانات لك عندنا على خادم لنحذفها.
- إن نسخ أندرويد الاحتياطي بيانات التطبيق إلى حسابك، فتُحذف تلك النسخة بوسائل Google، لا من داخل
  التطبيق.

لأي طلب حذف أو سؤال عن بياناتك، راسلنا على العنوان في آخر هذه السياسة.

## الأذونات

- الإنترنت وحالة الشبكة: لجلب المحطات والبودكاست والبث.
- خدمة الوسائط في الخلفية والاستيقاظ: ليستمر الصوت والشاشة مغلقة.
- الإشعارات: لعناصر التحكم في مشغّل الوسائط.
- تثبيت التطبيقات: في النسخة المنزّلة من صفحة الإصدارات، لتثبيت تحديث نزّلته أنت، وأندرويد يسألك مرة
  أخرى قبل التثبيت. نسخة المتاجر لا تطلب هذا الإذن وليس فيها محدّث.
- لا إذن للموقع أو جهات الاتصال أو الكاميرا أو الميكروفون أو التخزين العام.

## حقوقك

كل بياناتك على جهازك، فتستطيع الاطلاع عليها وتعديلها وحذفها من التطبيق مباشرة. لا نعالج بياناتك
الشخصية على خوادمنا، فلا يوجد عندنا سجل تطلب نسخة منه أو تصحيحه. وتستطيع سحب أي إذن من إعدادات
أندرويد في أي وقت، ويظل التطبيق يعمل بما لا يحتاج ذلك الإذن. ولك أن تشتكي إلى هيئة حماية البيانات في
بلدك إن كان لديك هذا الحق، ويسعدنا أن نسمع منك أولًا.

## التغييرات والتواصل

نحدّث هذه السياسة إذا تغيّرت ممارسات البيانات في التطبيق، ويبيّن التاريخ في أعلاها إصدارها. راجعها عند
تحديث التطبيق.

للتواصل بشأن الخصوصية: **jackgawe2@gmail.com**. اذكر موجة وطبيعة طلبك، ولا ترسل كلمات مرور أو بيانات
اعتماد.
