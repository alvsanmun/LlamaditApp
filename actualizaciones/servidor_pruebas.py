"""Servidor web de pruebas para las actualizaciones (emulador: http://10.0.2.2:8080/).

Como nginx: HTTP/1.1 con conexión persistente y descargas por partes (cabecera Range).
El `python -m http.server` normal cierra la conexión al terminar y, con la red del
emulador en Windows, los últimos bytes del APK a veces no llegan.

Uso: python actualizaciones/servidor_pruebas.py [carpeta] [puerto]
     (por defecto actualizaciones/salida y 8080)
"""
import os
import sys
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer


class Handler(SimpleHTTPRequestHandler):
    protocol_version = 'HTTP/1.1'

    def end_headers(self):
        if self.path.endswith('.json'):
            self.send_header('Cache-Control', 'no-cache')
        self.send_header('Accept-Ranges', 'bytes')
        super().end_headers()

    def do_GET(self):
        path = self.translate_path(self.path)
        rng = self.headers.get('Range')
        if not rng or not os.path.isfile(path) or not rng.startswith('bytes='):
            return super().do_GET()
        size = os.path.getsize(path)
        start, _, end = rng[6:].partition('-')
        start = int(start or 0)
        end = min(int(end) if end else size - 1, size - 1)
        if start >= size:
            self.send_error(416)
            return
        length = end - start + 1
        self.send_response(206)
        self.send_header('Content-Type', self.guess_type(path))
        self.send_header('Content-Range', f'bytes {start}-{end}/{size}')
        self.send_header('Content-Length', str(length))
        self.end_headers()
        with open(path, 'rb') as f:
            f.seek(start)
            left = length
            while left > 0:
                chunk = f.read(min(65536, left))
                if not chunk:
                    break
                self.wfile.write(chunk)
                left -= len(chunk)


if __name__ == '__main__':
    root = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), 'salida')
    port = int(sys.argv[2]) if len(sys.argv) > 2 else 8080
    server = ThreadingHTTPServer(('127.0.0.1', port), partial(Handler, directory=root))
    print(f'Sirviendo {root} en http://127.0.0.1:{port}/ (emulador: http://10.0.2.2:{port}/)')
    server.serve_forever()
