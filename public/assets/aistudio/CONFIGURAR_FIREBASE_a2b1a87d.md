# Guía rápida: Activar Sincronización en Tiempo Real con Firebase

Tu app **Gestión Operativa y Administrativa de Grupo Evasoft** ya tiene integrado el motor de **Firebase Firestore** con compresión automática de fotos.

## 5 pasos para que todos los celulares se sincronicen en tiempo real

1. Entra a **https://console.firebase.google.com** con tu cuenta de Google y crea un proyecto nuevo (por ejemplo `grupo-evasoft`).
2. En el menú izquierdo ve a **Build → Firestore Database** → **Crear base de datos** (elige **Modo de prueba** para empezar y la región más cercana).
3. Ve a **Configuración del proyecto (ícono de engrane) → Tus apps → Web (`</>`)**, registra la app y copia las 6 llaves (`apiKey`, `authDomain`, `projectId`, `storageBucket`, `messagingSenderId`, `appId`).
4. **Antes de compilar el APK**, abre `app/src/main/assets/grupo_evasoft_app.html`, busca `DEFAULT_FIREBASE_CONFIG` y pega ahí tus 6 llaves. Así **todos los celulares** a los que instales el APK ya nacerán conectados automáticamente.
   *(También puedes probarlas primero sin recompilar entrando como Súper Administrador al menú **Nube (Tiempo Real)** dentro de la app).*
5. Una vez conectada, presiona **Subir datos locales ahora** desde el Súper Administrador para cargar los usuarios, empleados, metas y folios iniciales.

## Reglas recomendadas en Firestore (producción básica)
Cuando termines de probar, cambia en Firestore → **Reglas** las reglas de expiración de 30 días para que la base no se cierre.
