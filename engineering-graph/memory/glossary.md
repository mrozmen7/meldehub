# Glossary — MeldeHub Terimler Sözlüğü

Agent'lar ve insanlar aynı dili konuşsun diye. Belirsizlik varsa bu dosya hakemdir.

## Süreç terimleri
- **Spec (şartname):** Bir görevin amacı + kapsamı + kabul kriterleri. Olmadan kod yazılmaz.
- **Gate (kapı):** Otomatik kontrol noktası. Geçemeyen iş bir sonraki aşamaya ilerleyemez. Gate karar vermez, ölçer.
- **Quality gate:** Test + derleme + mimari kontrollerden oluşan kapı. `scripts/run-quality-checks.sh` çalıştırır.
- **Security gate:** Secret taraması + bağımlılık açığı kontrolünden oluşan kapı. Kırmızıda retry yok, direkt escalate.
- **Human-in-the-loop (insan onayı):** Sistemin durup insandan karar beklediği zorunlu nokta.
- **Retry (yeniden deneme):** Kırmızı gate sonrası görevin, hata raporuyla (feedback) agent'a geri dönmesi.
- **Escalate (yükseltme):** Deneme sınırı dolunca veya güvenlik bulgusunda işin otomatik olarak insana devredilmesi.

## Graf / orkestrasyon terimleri
- **Node (düğüm):** Graftaki tek bir iş adımı (planner, implementer, gate...).
- **Edge (kenar):** İki düğüm arası koşulsuz geçiş: "A bitince hep B'ye git".
- **Conditional edge (koşullu kenar):** Gate sonucuna göre rota seçen geçiş: "yeşilse ileri, kırmızıysa geri".
- **State (durum):** Düğümler arasında akan paylaşılan veri paketi (`GraphState`). Grafiğin kısa süreli hafızası.
- **Interrupt:** LangGraph'te grafiğin kendini dondurması. İki türü var: **delegasyon interrupt'i** (uzman agent'ın kod yazmasını bekler) ve **onay interrupt'i** (insanın merge/reject kararını bekler).
- **Resume:** Donmuş grafiğe cevabı besleyip uyandırma işlemi (`Command(resume=...)`).
- **Checkpointer:** Graf durumunu kaydeden bileşen; duran grafın kaldığı yerden devamını sağlar.
- **MemorySaver:** Durumu RAM'de tutan checkpointer. Süreç kapanınca her şey uçar; tek süreçlik işlerde yeterli.
- **SqliteSaver:** Durumu diske (SQLite dosyası) yazan checkpointer. Süreçler arasında, hatta günler sonra bile devam sağlar.
- **thread_id:** Bir graf çalışmasının kimliği. Resume, doğru görevi bu kimlikle bulur.
- **Orchestrator (orkestra şefi):** Grafiği çalıştıran, görevleri agent'lara dağıtan bileşen.
- **Engineering Graph:** Geliştirme sürecinin graf olarak kodlanmış hali: görevler düğümler arasında akar.

## Canlı döngü terimleri
- **Task package (görev paketi):** Agent'a devredilen sözleşme dosyası: hedef, spec, hangi agent, kanıtın bırakılacağı yol; retry'da ayrıca `quality_feedback` (kırılan testin raporu).
- **Evidence (kanıt):** Agent'ın "ne ürettim, nasıl doğruladım, hafızaya etkisi ne, neyi dışarıda bıraktım" raporu. İnsan içindir; sistemin kararı exit code'a dayanır.
- **Exit code (çıkış kodu):** Bir programın bittiğinde döndürdüğü sayı: 0 = başarı, diğer her şey = hata. Gate'lerin ölçtüğü tek gerçek.
- **Delegasyon:** Grafiğin kod yazma işini uzman agent'a devretmesi; graf bu sırada donmuş bekler.
- **False green (yanıltıcı yeşil):** Kod bozukken gate'in YEŞİL dönmesi. En tehlikeli arıza türü: sistem "her şey yolunda" derken yolunda değildir. Faz 5'te yaşandı → ADR-0003.
- **Incremental compilation (artımlı derleme):** Sadece değişen dosyaları derleme optimizasyonu. Başarısız derlemelerden sonra "değişiklik yok" yanılgısına düşüp false green üretebilir (Maven'da yaşandı).
- **Clean build:** `target/` gibi tüm derleme çıktıları silinip sıfırdan derleme. Yavaştır ama tekrarlanabilir ve dürüsttür; gate'lerde zorunludur.

## Git / izolasyon terimleri
- **Worktree:** Aynı reponun ikinci bir fiziksel çalışma kopyası; kendi klasörü ve kendi dalı (branch) vardır. Agent izolasyonu için kullanılır — `scripts/worktree-new.sh` açar.
- **Branch (dal):** Aynı kod tabanında paralel bir zaman çizelgesi. Agent'ın denemeleri kendi dalında yaşar; main ancak merge ile etkilenir.
- **Merge:** Bir dalın işini başka bir dala (genelde main'e) katma işlemi. Bizde ancak gate'ler yeşil + insan onayı sonrası yapılır.
- **Fast-forward merge:** Main hiç ilerlemediyse merge'in "ok işaretini ileri alması" — birleştirme commit'i olmadan, temiz tarih.
- **İzolasyon:** Her işin kendi kum havuzunda (worktree + dal) yapılması; bir agent'ın dağınıklığı başkasını veya main'i kirletmez.

## Repository memory terimleri
- **ADR (Architecture Decision Record):** Bir mimari kararın belgesi: bağlam, karar, sonuçlar, alternatifler. Asla silinmez; geçersizse "superseded" olur.
- **Superseded (geçersiz kılındı):** Bir ADR'nin artık geçerli olmadığını ve yerini hangi yeni ADR'nin aldığını gösteren durum işareti.
- **Code-map:** Reponun haritası — ne nerede, kim kiminle konuşur. Gerçek yapıyla çelişirse derhal güncellenir.
- **Glossary:** Bu dosya — ortak dil sözlüğü.
- **Repository memory:** ADR + code-map + glossary üçlüsü; sistemin kalıcı hafızası.

## Backend terimleri
- **Maven:** Java'nın derleme + bağımlılık yöneticisi; `pom.xml`'i okur.
- **pom.xml:** Maven projesinin kimlik kartı: bağımlılıklar, Java sürümü, build ayarları.
- **Actuator:** Spring Boot'un üretim izleme eklentisi; `/actuator/health` endpoint'i uygulamanın nabzını dışarı verir (Kubernetes probe'ları buraya bağlanır).
- **Duman testi (smoke test):** "Uygulama ayağa kalkıyor mu?" sorusunu soran en temel test (Spring'de `contextLoads`). Adı elektronikten gelir: prize tak, duman çıkıyor mu bak.
- **Test izolasyonu:** Testin sonucu Docker, ağ, geliştiricinin ortam değişkeni veya ortak bir dış servis yerine yalnızca testin kurduğu kontrollü bağımlılıklara dayanmalıdır. MeldeHub Kafka olay testleri bunun için `@EmbeddedKafka` kullanır.
- **JPA (Jakarta Persistence):** Java nesnelerini veritabanı tablolarına bağlayan standart; SQL yazmadan kayıt okur/yazarsın.
- **Entity:** Veritabanı tablosunun Java sınıfı hali (`@Entity`). Bizde: `Case` ↔ `cases` tablosu.
- **Repository:** Veritabanı kapısı arayüzü; Spring Data JPA implementasyonu çalışma zamanında kendisi üretir.
- **DTO (Data Transfer Object):** API'nin dış dünyayla konuştuğu veri paketi; entity'yi dışarı açmayız, giriş/çıkış DTO iledir.
- **@Transactional:** "Ya hep ya hiç" garantisi: metot içindeki tüm veritabanı işlemleri tek pakette başarır veya geri alınır.
- **Zengin domain modeli (rich domain model):** İş kurallarının servis yerine domain nesnesinin içinde yaşaması (ör. `Case.changeStatus`). Kural atlatılamaz.
- **Durum makinesi (state machine):** Bir nesnenin hangi durumdan hangi duruma geçebileceğinin kurallı listesi (NEW→TRIAGED→...→CLOSED).
- **H2:** Bellek içi test veritabanı; testler gerçek PostgreSQL istemeden koşar.
- **Bean Validation:** `@NotBlank`, `@Email` gibi anotasyonlarla giriş verisi denetimi; controller'da `@Valid` ile devreye girer.

## Messaging / Kafka terimleri
- **Topic:** Kafka'da mesajların aktığı adlandırılmış kanal (`case-created`).
- **Partition:** Topic'in paralel bölümleri; aynı key'li mesajlar aynı partition'a → sıra garantisi.
- **Producer:** Topic'e mesaj basan taraf (bizde `CaseEventProducer`).
- **Consumer:** Topic'i okuyan taraf (bizde `RoutingConsumer`).
- **Consumer group:** Aynı mesajı paylaşarak okuyan consumer ekibi; farklı grup = herkes kendi kopyasını okur.
- **Offset:** Consumer'ın topic'te "nerede kaldığı"nın imi; yeniden başlatınca oradan devam eder.
- **DLQ / DLT (Dead Letter Queue/Topic):** Tekrarlanan denemelere rağmen işlenemeyen mesajın taşındığı kuyruk (`case-created.DLT`). Zehirli mesaj ana akışı kilitlemez.
- **Poison message (zehirli mesaj):** Consumer'ı sürekli hata verdirten bozuk mesaj; DLQ'nun varlık sebebi.
- **Event sözleşmesi:** Topic'e basılan veri formatı; minimal tutulur çünkü değişiklik tüm consumer'ları etkiler.
- **Outbox pattern:** DB kaydı ile event basımını atomik yapma deseni (önce DB'ye event satırı, sonra relay basar). Kafka kesintisinde event kaybını önler; Faz 11 backlog'unda.
- **@EmbeddedKafka:** Test içinde gerçek gömülü broker kaldıran Spring test desteği; mock'suz uçtan uca event testi.

## Domain terimleri (MeldeHub)
- **Meldung (ihbar):** Vatandaştan gelen bir bildirim (çukur, arıza, şikâyet).
- **Vaka (case):** İhbarın sisteme düşmüş, yönlendirilmiş hali.
- **SLA:** Bir vakanın çözülmesi gereken azami süre.

## Kubernetes terimleri
- **Kubernetes (K8s):** Container'lı uygulamaların istenen sayıda, istenen durumda çalışmasını yöneten platform. Bir hata sonrası Pod'u yeniden oluşturabilir; uygulama kodunun yerine iş kuralı yazmaz.
- **Cluster (küme):** Kubernetes'in yönettiği makineler ve yönetim bileşenlerinin tamamı. Yerelde Docker Desktop tek node'lu bir cluster sağlar.
- **Node (makine):** Pod'ların üzerinde çalıştığı fiziksel veya sanal makine. Yerel cluster'da `docker-desktop` tek node'dur.
- **Pod:** Kubernetes'in planladığı en küçük çalıştırma birimi; çoğu MeldeHub bileşeninde bir ana container içerir.
- **Namespace (ad alanı):** Aynı cluster içinde kaynakları mantıksal olarak ayıran çalışma alanı. `meldehub-dev`, MeldeHub yerel geliştirme kaynaklarının sınırıdır; güvenlik sınırı değildir.
- **Manifest:** Kubernetes'e “hangi kaynağın hangi durumda olmasını istiyorum?” diyen YAML dosyası. `k8s/base/namespace.yaml` bir manifesttir.
- **Desired state (istenen durum):** YAML ile tarif edilen hedef durum. Kubernetes denetleyicileri gerçek durumu bu hedefe yaklaştırmaya çalışır.
- **kubectl:** İnsan veya CI'ın Kubernetes API'sine manifest uygulamak ve kaynak durumunu görmek için kullandığı komut satırı istemcisi.
- **GitOps:** İstenen durumun Git'te tutulduğu, onaylı değişikliklerin bir teslim sistemi tarafından kümeye uzlaştırıldığı operasyon yaklaşımı. Yerel eğitimdeki doğrudan `kubectl apply` bunun production karşılığı değildir.
- **Deployment:** İstenen sayıda aynı Pod'un çalışmasını ve güncelleme sırasında değiştirilmesini yöneten Kubernetes kaynağı.
- **Replica:** Deployment'ın istediği aynı uygulama Pod'u kopyası. MeldeHub backend iki replica ile stateless çalışacak şekilde tasarlanır.
- **Liveness probe (canlılık yoklaması):** Process gerçekten çalışıyor mu? Başarısızsa Kubernetes container'ı yeniden başlatır; dış bağımlılıkları burada ölçmek restart fırtınası yaratabilir.
- **Readiness probe (hazırlık yoklaması):** Pod trafik almaya hazır mı? Başarısızsa Pod çalışır kalır ama Service trafik göndermez.
- **Startup probe (başlangıç yoklaması):** Yavaş açılan uygulamaya başlangıç süresi tanır; başarılı olana kadar liveness/readiness kararlarını erteler.
- **Resource request/limit:** Request scheduler'a Pod için ayrılması gereken asgari CPU/RAM'i, limit ise container'ın aşamayacağı üst sınırı söyler.
- **Service:** Pod'ların değişken IP'lerinin önünde duran sabit ağ adı ve trafik yönlendirme nesnesi. Pod üretmez; selector ile bulduğu Ready Pod endpoint'lerine istek yollar.
- **ClusterIP:** Varsayılan Service türü. Service'e yalnızca aynı Kubernetes cluster'ından erişilebilir; internete port açmaz.
- **Selector:** Service veya Deployment'ın bir kaynak grubunu etiketlerine bakarak seçme kuralı. Yanlış selector boş endpoint üretir.
- **EndpointSlice:** Kubernetes'in bir Service'in hangi Ready Pod IP/portlarına trafik gönderebileceğini tuttuğu kayıt. Eski `Endpoints` nesnesinin ölçeklenebilir karşılığıdır.
- **Kubernetes DNS:** Cluster içi isim çözümleme sistemi. Örneğin aynı namespace'teki bir Pod `meldehub-backend` adıyla backend Service'ini bulur.
- **ConfigMap:** Gizli olmayan çalışma zamanı ayarlarını (adres, özellik bayrağı gibi) Pod'a vermek için Kubernetes nesnesi. Şifre veya token saklanmaz.
- **Secret:** Parola, token ve anahtar gibi gizli çalışma zamanı verisi için Kubernetes nesnesi. Base64 şifreleme değildir; production'da erişim denetimi ve harici secret yöneticisi gerekir.
- **StatefulSet:** PostgreSQL veya Kafka gibi sabit Pod adı ve kalıcı disk isteyen uygulamaları yöneten Kubernetes kaynağı. Deployment'tan farklı olarak kimlik ve sıralı yaşam döngüsü sağlar.
- **PersistentVolumeClaim (PVC):** Pod'un istediği kalıcı diski tarif eden talep. Pod yeniden oluşsa da aynı PVC bağlanırsa veri korunur.
- **Headless Service:** `clusterIP: None` olan Service. Trafiği tek sanal IP'ye dağıtmak yerine StatefulSet Pod'larına DNS kimliği sağlar.
- **KRaft:** Kafka'nın ZooKeeper olmadan controller quorum ile kendi metadata'sını yönettiği çalışma modu.
- **Health endpoint (sağlık ucu):** Uygulamanın canlılık veya trafik almaya hazırlık durumunu döndüren sınırlı HTTP yolu. Kubernetes kubelet'i kullanıcı JWT'si taşımadığı için `/livez` ve `/readyz` anonim, minimal yanıt vermelidir.
