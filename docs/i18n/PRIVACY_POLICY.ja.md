# プライバシーポリシー — GlossMark

**発効日:** 2026年12月27日  
**開発者 / データ管理者:** Northfield Software LTD (マニ・シン / Maani Singh)  
**住所:** 89 Queens Head Road, Birmingham, UK  
**サポートおよびプライバシーのお問い合わせ:** `maanindersinghsidhu@gmail.com` | `+447821354276`  
**公開ポリシーURL:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark

## 1. ローカルファースト ガレージアーキテクチャ
GlossMarkは、ディテイリングベイや移動式バンの内部で100%オフラインで動作するように設計されています。車両のウォークアラウンド、16ゾーンの塗装膜厚計の読み取り値、不具合ピンのログ、ショップの時間単価、セラミックコーティングのSKU利益率、顧客の署名ストロークは、デバイス上の暗号化されたアプリプライベートSQLiteデータベース（Room）とJetpack DataStore設定にローカルに保存されます。アカウント登録の要求、広告SDKの埋め込み、行動追跡の実行は行いません。

## 2. オプションのクラウド同期と認証
スタジオ設定画面でGoogle Credential Manager経由でのサインインを任意に選択した場合：
- 認証は、Google Identity Servicesおよびテナント分離されたFirebase認証（`gloss-mark-83way`）を介して処理されます。
- ショップのウォークアラウンドやスタジオ料金の設定は、厳格なテナントロックされたFirestoreセキュリティルールによって保護された、当社の指定Cloud Firestoreデータベース（`gloss-mark`）内の認証済みユーザーネームスペース（`/users/{uid}/...`）の下に厳密に同期されます。
- いつでもサインアウトするか、完全なオフラインローカル機能を維持したまま即座に同期を停止できます。

## 3. 写真、カメラ、およびAI不具合分析
- **CameraX スワールマーク発見ライト:** ウォークアラウンド写真を撮影するためにオプションのライト検査カメラを開き、アプリプライベートキャッシュストレージ（`FileProvider`）内に保存する場合にのみ、カメラの許可が要求されます。
- **システムフォトピッカー:** 既存のウォークアラウンド写真を選択する際、GlossMarkはプライバシーに配慮したAndroidのフォトピッカー（`PickMultipleVisualMedia`）を使用し、広範なギャラリーストレージ権限（`READ_MEDIA_IMAGES`）を要求することは一切ありません。
- **Gemini 2.5 Flash 不具合アナライザー:** **パネルを分析して段階を推定**を押したときに明示的に送信した最大4枚のパネル写真のみが、構造化されたJSON不具合タグ、研磨段階の推定、および顧客ケアノートを生成するために、Firebase AI Logic（`gemini-2.5-flash`）に安全に送信されます。オフライン時、GlossMarkは代わりに決定論的なオンデバイス推定量を使用します。

## 4. 決済と Google Play ビリング
オプションのProサブスクリプション（`glossmark_pro_monthly`、`glossmark_pro_yearly`）および買い切り（`glossmark_pro_lifetime`）は、Google Play Billing Library v8によって独占的に処理されます。Northfield Software LTDは、お客様のクレジットカードや決済手段の詳細を受け取ったり保存したりすることはありません。

## 5. エクスポートとデータ管理
CSV検査レポート、プレーンテキストの見積もり、JSONバックアップ、ブランド付きPDF証明書はデバイス上でローカルに生成され、Androidのシステム共有シートまたはストレージアクセスフレームワーク（`CreateDocument`）を開始したときにのみ共有されます。CSV出力には、スプレッドシートを保護するためにRFC-4180数式インジェクションエスケープ（`=`、`+`、`-`、`@`）が適用されます。

## 6. お子様のプライバシーと連絡先
GlossMarkは、13歳未満のお子様を対象としていない商用B2Bカーディテイリングツールです。データ削除のリクエストやプライバシーに関するご質問は、`maanindersinghsidhu@gmail.com` までメールでお問い合わせください。
