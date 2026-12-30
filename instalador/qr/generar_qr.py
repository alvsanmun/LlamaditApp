"""Genera el código QR para instalar LlamaditApp sin ordenador.

En un móvil recién restablecido, en la primera pantalla de bienvenida se toca 6 veces
en la pantalla y se escanea este QR: Android descarga el APK, lo instala, lo hace
Device Owner y LlamaditApp arranca en modo quiosco al acabar el asistente.

Uso (necesita: pip install "qrcode[pil]"):
    python generar_qr.py                              # APK de la última versión de GitHub
    python generar_qr.py --idioma es_ES --zona Europe/Madrid
    python generar_qr.py --url http://10.0.2.2:8766/LlamaditApp.apk --wifi-ssid AndroidWifi
    python generar_qr.py --wifi-ssid MiWifi --wifi-password secreto --salida qr.png

El QR solo vale para APK firmados con la clave de LlamaditApp: lleva la huella SHA-256
de su certificado y Android rechaza cualquier otro.
"""
import argparse
import base64
import json

import qrcode

# Certificado de firma de LlamaditApp (CN=alvsanmun), el de las versiones de GitHub.
FIRMA_SHA256 = '937a3bf250f237881835706b773d2f5a190910c0dbe7b36ae707f75bdcaf171d'
URL_POR_DEFECTO = 'https://github.com/alvsanmun/LlamaditApp/releases/latest/download/LlamaditApp.apk'
ADMIN = 'com.launcherfacil.app/com.launcherfacil.app.kiosk.AdminReceiver'


def contenido(url, firma, ssid=None, clave=None, seguridad=None, idioma=None, zona=None):
    datos = {
        'android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME': ADMIN,
        'android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION': url,
        'android.app.extra.PROVISIONING_DEVICE_ADMIN_SIGNATURE_CHECKSUM':
            base64.urlsafe_b64encode(bytes.fromhex(firma)).decode().rstrip('='),
        # Sin esto Android desactiva las apps del sistema (Teléfono, Contactos, Cámara...).
        'android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED': True,
    }
    # El QR se lee antes de elegir el idioma: sin esto el móvil se queda en el de fábrica (inglés).
    if idioma:
        datos['android.app.extra.PROVISIONING_LOCALE'] = idioma
    if zona:
        datos['android.app.extra.PROVISIONING_TIME_ZONE'] = zona
    if ssid:
        datos['android.app.extra.PROVISIONING_WIFI_SSID'] = ssid
        datos['android.app.extra.PROVISIONING_WIFI_SECURITY_TYPE'] = seguridad or ('WPA' if clave else 'NONE')
        if clave:
            datos['android.app.extra.PROVISIONING_WIFI_PASSWORD'] = clave
    return json.dumps(datos, separators=(',', ':'))


def main():
    p = argparse.ArgumentParser(description='Código QR para instalar LlamaditApp sin ordenador.')
    p.add_argument('--url', default=URL_POR_DEFECTO, help='Dirección del APK (por defecto, la última versión de GitHub).')
    p.add_argument('--firma', default=FIRMA_SHA256, help='SHA-256 del certificado de firma, en hexadecimal.')
    p.add_argument('--wifi-ssid', help='Red Wi-Fi a la que se conecta el móvil para descargar el APK (opcional).')
    p.add_argument('--wifi-password', help='Contraseña de esa red.')
    p.add_argument('--wifi-security', choices=['NONE', 'WPA', 'WEP'], help='Por defecto WPA si hay contraseña, NONE si no.')
    p.add_argument('--idioma', help='Idioma en el que queda el móvil, por ejemplo es_ES (opcional).')
    p.add_argument('--zona', help='Zona horaria, por ejemplo Europe/Madrid (opcional).')
    p.add_argument('--salida', default='qr-instalar-llamaditapp.png', help='Imagen PNG que se crea.')
    a = p.parse_args()
    texto = contenido(a.url, a.firma, a.wifi_ssid, a.wifi_password, a.wifi_security, a.idioma, a.zona)
    qrcode.make(texto, error_correction=qrcode.constants.ERROR_CORRECT_M, box_size=10, border=4).save(a.salida)
    print(texto if not a.wifi_password else texto.replace(a.wifi_password, '***'))
    print('QR guardado en', a.salida)


if __name__ == '__main__':
    main()
