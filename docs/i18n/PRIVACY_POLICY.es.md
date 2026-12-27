# Política de Privacidad — GlossMark

**Fecha de vigencia:** 27 de diciembre de 2026  
**Desarrollador / Responsable del tratamiento:** Northfield Software LTD (Maani Singh)  
**Dirección:** 89 Queens Head Road, Birmingham, Reino Unido  
**Contacto de Soporte y Privacidad:** `maanindersinghsidhu@gmail.com` | `+447821354276`  
**URL de la política alojada:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark

## 1. Arquitectura de Taller Local Primero
GlossMark está diseñada para operar 100% sin conexión dentro de talleres de detailing y furgonetas móviles. Las inspecciones de vehículos, las lecturas de micrómetro de 16 zonas, los registros de marcas de defectos, las tarifas por hora del taller, los márgenes de SKU de recubrimiento cerámico y los trazos de firma del cliente se almacenan localmente en su dispositivo en una base de datos SQLite cifrada privada de la aplicación (Room) y en las preferencias de Jetpack DataStore. No requerimos registro de cuenta, no integramos SDKs de publicidad ni realizamos seguimiento de comportamiento.

## 2. Sincronización en la Nube y Autenticación Opcionales
Si decide voluntariamente iniciar sesión a través de Google Credential Manager en la pantalla de Configuración de Estudio:
- La autenticación se procesa mediante Google Identity Services y Firebase Authentication aislado por inquilino (`gloss-mark-83way`).
- Las inspecciones de su taller y la configuración de tarifas se sincronizan estrictamente bajo su espacio de nombres de usuario autenticado (`/users/{uid}/...`) en nuestra base de datos Cloud Firestore nombrada (`gloss-mark`), protegida por estrictas reglas de seguridad de Firestore bloqueadas por inquilino.
- Puede cerrar sesión en cualquier momento o detener la sincronización de inmediato conservando la funcionalidad local sin conexión completa.

## 3. Fotos, Cámara y Análisis de Defectos por IA
- **Linterna buscador de remolinos CameraX:** El permiso de cámara se solicita únicamente si abre la cámara de inspección opcional con linterna para capturar una foto de inspección dentro del almacenamiento caché privado de la aplicación (`FileProvider`).
- **Selector de fotos del sistema:** Al seleccionar fotos de inspección existentes, GlossMark utiliza el Selector de fotos de Android que preserva la privacidad (`PickMultipleVisualMedia`) y nunca solicita permisos amplios de almacenamiento de galería (`READ_MEDIA_IMAGES`).
- **Analizador de defectos Gemini 2.5 Flash:** Solo las hasta 4 fotos de paneles que envíe explícitamente al presionar **Analizar panel y estimar etapa** se transmiten de forma segura a Firebase AI Logic (`gemini-2.5-flash`) para generar etiquetas de defectos JSON estructuradas, estimaciones de etapas de corrección y notas de atención al cliente. Cuando no hay conexión, GlossMark utiliza su estimador determinista en el dispositivo.

## 4. Pagos y Facturación de Google Play
Las suscripciones Pro opcionales (`glossmark_pro_monthly`, `glossmark_pro_yearly`) y los desbloqueos de por vida (`glossmark_pro_lifetime`) se procesan exclusivamente mediante Google Play Billing Library v8. Northfield Software LTD nunca recibe ni almacena los detalles de su tarjeta de crédito o instrumento de pago.

## 5. Exportaciones y Control de Datos
Los informes de inspección CSV, cotizaciones en texto plano, copias de seguridad JSON y certificados PDF personalizados se generan localmente en su dispositivo y se comparten únicamente cuando inicia la hoja de compartir del sistema Android o el Framework de acceso a almacenamiento (`CreateDocument`). Las salidas CSV aplican escape de inyección de fórmulas RFC-4180 (`=`, `+`, `-`, `@`) para proteger las hojas de cálculo.

## 6. Privacidad de Menores y Contacto
GlossMark es una herramienta comercial B2B de detailing automotriz no dirigida a menores de 13 años. Para solicitudes de eliminación de datos o preguntas de privacidad, envíe un correo electrónico a `maanindersinghsidhu@gmail.com`.
