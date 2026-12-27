# Política de Privacidade — GlossMark

**Data de Vigência:** 27 de dezembro de 2026  
**Desenvolvedor / Controlador de Dados:** Northfield Software LTD (Maani Singh)  
**Endereço:** 89 Queens Head Road, Birmingham, Reino Unido  
**Contato de Suporte e Privacidade:** `maanindersinghsidhu@gmail.com` | `+447821354276`  
**URL da Política Hospedada:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark

## 1. Arquitetura de Oficina Local Primeiro
O GlossMark foi projetado para operar 100% offline dentro de baias de estética automotiva e vans móveis. Inspeções de veículos, leituras de micrômetro de espessura de pintura de 16 zonas, registros de pinos de defeitos, taxas horárias da oficina, margens de SKU de revestimento cerâmico e traços de assinatura do cliente são armazenados localmente no seu dispositivo em um banco de dados SQLite criptografado privado do aplicativo (Room) e preferências do Jetpack DataStore. Não exigimos cadastro de conta, não incorporamos SDKs de anúncios e não realizamos rastreamento comportamental.

## 2. Sincronização em Nuvem e Autenticação Opcionais
Se você optar voluntariamente por fazer login via Google Credential Manager na tela de Configurações do Estúdio:
- A autenticação é processada por meio dos Serviços de Identidade do Google e Autenticação do Firebase isolada por locatário (`gloss-mark-83way`).
- Suas inspeções de oficina e configurações de taxas de estúdio são sincronizadas estritamente sob o seu namespace de usuário autenticado (`/users/{uid}/...`) em nosso banco de dados Cloud Firestore nomeado (`gloss-mark`), protegido por rigorosas regras de segurança do Firestore bloqueadas por locatário.
- Você pode sair a qualquer momento ou interromper a sincronização imediatamente, mantendo total funcionalidade local offline.

## 3. Fotos, Câmera e Análise de Defeitos por IA
- **Lanterna detector de hologramas CameraX:** A permissão da câmera é solicitada apenas se você abrir a câmera de inspeção opcional com lanterna para capturar uma foto de inspeção no armazenamento de cache privado do aplicativo (`FileProvider`).
- **Seletor de Fotos do Sistema:** Ao selecionar fotos de inspeção existentes, o GlossMark usa o Seletor de Fotos do Android que preserva a privacidade (`PickMultipleVisualMedia`) e nunca solicita permissões amplas de armazenamento da galeria (`READ_MEDIA_IMAGES`).
- **Analisador de Defeitos Gemini 2.5 Flash:** Apenas as até 4 fotos de painel que você envia explicitamente ao pressionar **Analisar Painel e Estimar Etapa** são transmitidas com segurança para o Firebase AI Logic (`gemini-2.5-flash`) para gerar tags de defeito JSON estruturadas, estimativas de etapas de correção e notas de atendimento ao cliente. Quando offline, o GlossMark usa seu estimador determinístico no dispositivo.

## 4. Pagamentos e Faturamento do Google Play
Assinaturas Pro opcionais (`glossmark_pro_monthly`, `glossmark_pro_yearly`) e desbloqueios vitalícios (`glossmark_pro_lifetime`) são processados exclusivamente pela Google Play Billing Library v8. A Northfield Software LTD nunca recebe ou armazena os detalhes do seu cartão de crédito ou instrumento de pagamento.

## 5. Exportações e Controle de Dados
Relatórios de inspeção CSV, orçamentos em texto simples, backups JSON e certificados PDF com marca são gerados localmente no seu dispositivo e compartilhados apenas quando você inicia a folha de compartilhamento do sistema Android ou o Framework de Acesso a Armazenamento (`CreateDocument`). As saídas CSV aplicam escape de injeção de fórmula RFC-4180 (`=`, `+`, `-`, `@`) para proteger planilhas.

## 6. Privacidade de Crianças e Contato
O GlossMark é uma ferramenta comercial B2B de estética automotiva não direcionada a menores de 13 anos. Para solicitações de exclusão de dados ou dúvidas de privacidade, envie um e-mail para `maanindersinghsidhu@gmail.com`.
