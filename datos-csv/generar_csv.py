"""
Genera los archivos CSV de prueba para la carga masiva por SOAP (simulador RutaAndina).

    python generar_csv.py

Crea en esta carpeta:
  vehiculo_5000.csv, vehiculo_10000.csv, vehiculo_100000.csv
  usuarios_5000.csv, usuarios_10000.csv, usuarios_100000.csv
  vehiculo_con_errores.csv  (20 filas: 12 válidas y 8 con un error distinto cada una)

Los datos son ficticios pero cumplen las reglas del backend:
  - VIN de 17 caracteres sin I, O ni Q, único (prefijo del fabricante + correlativo).
  - Placa ecuatoriana ABC-1234 única (o vacía si el vehículo es nuevo).
  - Marca escrita por su nombre, tal como está en el catálogo de bd.sql.
  - Cédulas ecuatorianas con dígito verificador correcto (módulo 10), únicas.
  - password_hash: un hash BCrypt distinto por usuario (clave de demostración Concesionaria2026).
    Python no trae BCrypt, así que los hashes los calcula HashesBcrypt.java con la misma
    librería del backend (spring-security-crypto, que Maven ya dejó en ~/.m2). Requiere Java.
Se usa una semilla fija: cada ejecución produce los mismos datos, salvo los hashes, que
llevan una sal aleatoria nueva cada vez (así funciona BCrypt).
"""
import csv
import os
import random
import subprocess
from datetime import date, datetime, timedelta
from pathlib import Path

CARPETA = Path(__file__).resolve().parent
SEMILLA = 2026
HOY = date(2026, 12, 10)

CLAVE_DEMO = "Concesionaria2026"

# Marca -> (prefijo VIN del fabricante, modelos con precio base de un 0 km)
MARCAS = {
    "Toyota": ("JTD", [("Corolla", 27990), ("Yaris", 19990), ("RAV4", 38990), ("Hilux", 42990), ("Fortuner", 51990)]),
    "Chevrolet": ("9BG", [("Onix", 17990), ("Tracker", 25990), ("Captiva", 29990), ("D-Max", 36990), ("Groove", 18990)]),
    "Kia": ("KNA", [("Rio", 18990), ("Sportage", 34990), ("Seltos", 27990), ("Picanto", 14990), ("Sorento", 46990)]),
    "Hyundai": ("KMH", [("Accent", 18490), ("Tucson", 35990), ("Creta", 26990), ("Santa Fe", 47990), ("Grand i10", 14490)]),
    "Mazda": ("JM1", [("Mazda 2", 19990), ("Mazda 3", 26990), ("CX-30", 29900), ("CX-5", 36990), ("BT-50", 39990)]),
    "Nissan": ("3N1", [("Versa", 19490), ("Kicks", 23990), ("X-Trail", 37990), ("Frontier", 40990), ("Sentra", 25990)]),
    "Ford": ("8AF", [("Ranger", 41500), ("Territory", 33990), ("Escape", 36990), ("Explorer", 55990), ("Maverick", 34990)]),
    "Volkswagen": ("9BW", [("T-Cross", 26700), ("Polo", 19990), ("Virtus", 22990), ("Tiguan", 41990), ("Amarok", 49990)]),
    "Renault": ("93Y", [("Duster", 21990), ("Kwid", 12990), ("Stepway", 17990), ("Koleos", 37990), ("Oroch", 26990)]),
    "Great Wall": ("LGW", [("Poer", 32990), ("Wingle 7", 25990), ("Haval H6", 34990), ("Haval Jolion", 26990), ("Tank 300", 52990)]),
}
COLORES = ["Blanco", "Negro", "Gris", "Plata", "Rojo", "Azul", "Verde", "Beige", "Vino", "Gris oscuro", "Blanco perla", "Azul marino"]
# Primera letra de la placa según la provincia (Pichincha P, Guayas G, Azuay A, ...)
LETRAS_PROVINCIA = "PGAIMTLOHCKNEUSRYBWQXZJV"
ALFABETO_VIN = "ABCDEFGHJKLMNPRSTUVWXYZ0123456789"  # sin I, O ni Q

NOMBRES_F = ["María", "Daniela", "Valeria", "Gabriela", "Camila", "Paola", "Fernanda", "Lucía", "Sofía", "Isabel", "Verónica"]
NOMBRES_M = ["José", "Carlos", "Andrés", "Luis", "Jorge", "Diego", "Santiago", "Mateo", "Martín", "Esteban", "Pablo"]
APELLIDOS = ["Andrade", "Benítez", "Cevallos", "Castro", "Espinoza", "Freire", "García", "Guerrero", "Jaramillo", "León",
             "Mora", "Morales", "Navarrete", "Núñez", "Ortiz", "Paredes", "Quishpe", "Ramírez", "Salazar", "Torres",
             "Vásconez", "Villacís", "Zambrano", "Yépez"]
ROLES = ["VENDEDOR"] * 8 + ["JEFE_VENTAS"]

# Datos ya cargados por bd.sql: no se repiten.
PLACAS_SEMILLA = {"PCD-4821", "GBA-7316", "ABC-1023", "PBX-3390", "TCA-2209", "IBD-5520"}
CEDULAS_SEMILLA = {"1740123458", "0940123458", "0140123456", "1840123457", "1040123455"}


def revolver(n: int, modulo: int) -> int:
    """Permutación de 0..modulo-1 (multiplicar por un número coprimo): valores únicos que no se ven correlativos."""
    return (n * 7_368_787 + 1_234_567) % modulo


def vin(prefijo: str, n: int, aleatorio: random.Random) -> str:
    """Prefijo de 3 + 4 caracteres de "descripción" al azar + 10 que codifican n (único)."""
    descripcion = "".join(aleatorio.choice(ALFABETO_VIN) for _ in range(4))
    n = revolver(n, len(ALFABETO_VIN) ** 10)
    correlativo = ""
    for _ in range(10):
        n, resto = divmod(n, len(ALFABETO_VIN))
        correlativo = ALFABETO_VIN[resto] + correlativo
    return prefijo + descripcion + correlativo


def placa(n: int) -> str:
    """n -> placa única: letra de provincia + 2 letras + 4 números."""
    n = revolver(n, 9000 * 625 * len(LETRAS_PROVINCIA))
    numero = 1000 + n % 9000
    n //= 9000
    letras = "ABCDEFGHIJKLMNOPRSTUVWXYZ"
    segunda, tercera = letras[n % 25], letras[(n // 25) % 25]
    provincia = LETRAS_PROVINCIA[(n // 625) % len(LETRAS_PROVINCIA)]
    return f"{provincia}{segunda}{tercera}-{numero}"


def digito_verificador(nueve: str) -> int:
    suma = 0
    for i, c in enumerate(nueve):
        d = int(c) * (2 if i % 2 == 0 else 1)
        suma += d - 9 if d > 9 else d
    return (10 - suma % 10) % 10


def cedula(n: int) -> str:
    """n -> cédula válida y única: provincia 01-24, tercer dígito 0-5, 6 dígitos del correlativo."""
    provincia = n % 24 + 1
    tercero = (n // 24) % 6
    resto = (n // 144) % 1_000_000
    nueve = f"{provincia:02d}{tercero}{resto:06d}"
    return nueve + str(digito_verificador(nueve))


def fila_vehiculo(i: int, aleatorio: random.Random, placas_usadas: set) -> list:
    marca = aleatorio.choice(list(MARCAS))
    prefijo, modelos = MARCAS[marca]
    modelo, precio_base = aleatorio.choice(modelos)
    nuevo = aleatorio.random() < 0.45
    ingreso = HOY - timedelta(days=aleatorio.randint(0, 3 * 365))
    if nuevo:
        anio = min(ingreso.year + aleatorio.choice([0, 1]), 2027)
        km, precio, numero_placa = 0, precio_base * aleatorio.uniform(0.97, 1.06), ""
    else:
        anio = aleatorio.randint(2015, ingreso.year)
        edad = max(ingreso.year - anio, 0) + aleatorio.random()
        km = int(edad * aleatorio.randint(9000, 22000))
        precio = precio_base * max(0.35, 0.88 - 0.06 * edad) * aleatorio.uniform(0.92, 1.05)
        numero_placa = placa(i)
        while numero_placa in PLACAS_SEMILLA or numero_placa in placas_usadas:
            numero_placa = placa(i + 7_919_000)
        placas_usadas.add(numero_placa)
    estado = "RESERVADO" if aleatorio.random() < 0.12 else ("DISPONIBLE" if aleatorio.random() < 0.8 else "")
    return [vin(prefijo, i, aleatorio), numero_placa, marca, modelo, anio, aleatorio.choice(COLORES), km,
            f"{round(precio / 10) * 10 - 0.01:.2f}", ingreso.isoformat(), estado]


def hashes_bcrypt(cantidad: int) -> list[str]:
    """Pide a HashesBcrypt.java `cantidad` hashes BCrypt de la clave de demostración, cada uno con su sal."""
    m2 = Path.home() / ".m2" / "repository"
    try:
        jars = [max((m2 / "org/springframework/security/spring-security-crypto").glob("*/spring-security-crypto-*[0-9].jar")),
                max((m2 / "commons-logging/commons-logging").glob("*/commons-logging-*[0-9].jar"))]
    except ValueError:
        raise SystemExit("Falta spring-security-crypto en ~/.m2: compile primero el backend (mvnw package).")
    salida = subprocess.run(["java", "-cp", os.pathsep.join(map(str, jars)),
                             str(CARPETA / "HashesBcrypt.java"), str(cantidad), CLAVE_DEMO],
                            check=True, capture_output=True, text=True).stdout.split()
    if len(salida) != cantidad or len(set(salida)) != cantidad:
        raise SystemExit("HashesBcrypt.java no devolvió hashes distintos para todos los usuarios.")
    return salida


def fila_usuario(i: int, sufijo: int, aleatorio: random.Random, password_hash: str) -> list:
    nombres = aleatorio.choice([NOMBRES_F, NOMBRES_M])
    nombre, segundo = aleatorio.sample(nombres, 2)
    ap1, ap2 = aleatorio.sample(APELLIDOS, 2)
    usuario = f"{nombre}.{ap1}{sufijo}".lower()
    for a, b in (("á", "a"), ("é", "e"), ("í", "i"), ("ó", "o"), ("ú", "u"), ("ñ", "n")):
        usuario = usuario.replace(a, b)
    numero = cedula(i + 50_000)
    while numero in CEDULAS_SEMILLA:
        numero = cedula(i + 9_000_000)
    creado = datetime(2024, 1, 1) + timedelta(seconds=aleatorio.randint(0, 3 * 365 * 24 * 3600))
    creado = min(creado, datetime(2026, 12, 9, 18, 0))
    return [usuario, password_hash, f"{nombre} {segundo} {ap1} {ap2}", aleatorio.choice(ROLES), numero,
            creado.strftime("%Y-%m-%d %H:%M:%S")]


def escribir(nombre: str, encabezado: list, filas) -> None:
    ruta = CARPETA / nombre
    with ruta.open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(encabezado)
        w.writerows(filas)
    print(f"{nombre}: {sum(1 for _ in ruta.open(encoding='utf-8')) - 1} filas")


def main() -> None:
    encabezado_v = ["vin", "placa", "marca", "modelo", "anio", "color", "kilometraje", "precio", "fecha_ingreso", "estado"]
    encabezado_u = ["username", "password_hash", "nombre_completo", "rol", "cedula", "creado_en"]
    for total in (5_000, 10_000, 100_000):
        aleatorio = random.Random(SEMILLA + total)
        placas = set()
        # Cada archivo usa su propio rango de correlativos: se pueden cargar los tres sin choques.
        base = {5_000: 1_000_000, 10_000: 2_000_000, 100_000: 3_000_000}[total]
        escribir(f"vehiculo_{total}.csv", encabezado_v, (fila_vehiculo(base + i, aleatorio, placas) for i in range(total)))
        aleatorio = random.Random(SEMILLA * 7 + total)
        # Sufijos 1-5000, 5001-15000 y 15001-115000: los usuarios de los tres archivos no se repiten.
        primero = {5_000: 1, 10_000: 5_001, 100_000: 15_001}[total]
        hashes = hashes_bcrypt(total)
        escribir(f"usuarios_{total}.csv", encabezado_u,
                 (fila_usuario(base + i, primero + i, aleatorio, hashes[i]) for i in range(total)))

    aleatorio = random.Random(SEMILLA)
    validas = [fila_vehiculo(9_000_000 + i, aleatorio, set()) for i in range(12)]
    errores = [
        ["JTDXK2DEG0D83016O", "", "Toyota", "Yaris", 2025, "Blanco", 0, "19990.00", "2026-11-02", ""],      # VIN con O
        ["9BGABCD12345XYZ78", "PB-123", "Chevrolet", "Onix", 2022, "Rojo", 30000, "13990.00", "2026-03-15", ""],  # placa
        ["KNAXYZ12345ABCD67", "", "Ferrari", "Roma", 2025, "Rojo", 0, "250000.00", "2026-10-01", ""],      # marca
        ["KMHXYZ12345ABCD68", "", "Hyundai", "Creta", 1985, "Gris", 0, "26990.00", "2026-10-01", ""],      # año
        ["JM1XYZ12345ABCD69", "", "Mazda", "CX-5", 2025, "Azul", 0, "36.990,00", "2026-10-01", ""],        # precio
        ["3N1XYZ12345ABCD70", "", "Nissan", "Kicks", 2025, "Plata", 0, "23990.00", "2025-02-30", ""],      # fecha imposible
        ["8AFXYZ12345ABCD71", "", "Ford", "Ranger", 2025, "Negro", -50, "41500.00", "2026-10-01", ""],     # km negativo
        [validas[0][0], "", "Kia", "Rio", 2025, "Blanco", 0, "18990.00", "2026-10-01", ""],                # VIN repetido en el archivo
    ]
    filas = validas[:6] + errores[:4] + validas[6:] + errores[4:]
    escribir("vehiculo_con_errores.csv", encabezado_v, filas)


if __name__ == "__main__":
    main()
