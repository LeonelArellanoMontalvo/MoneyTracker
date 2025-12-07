# 💰 MoneyTracker: Gestión Financiera Personal

![Badge de Estatus]
Una aplicación móvil nativa para Android diseñada para la gestión y el seguimiento eficiente de ingresos y gastos personales. MoneyTracker ofrece control presupuestario por ciclo, conversión de divisas local y herramientas visuales de análisis.

---

## 📋 Funcionalidades Principales

* **Registro Transaccional:** Captura rápida de ingresos y gastos con campos para monto, fecha, categoría y método de pago.
* **Gestión de Presupuesto por Ciclo:** El usuario define el día de inicio de su ciclo presupuestario, permitiendo un seguimiento más preciso que el mes natural.
* **Alertas Proactivas:** Notificaciones inmediatas al alcanzar el **80% del límite** de presupuesto o al exceder el total.
* **Estadísticas Gráficas:** Visualización de la evolución del saldo (Gráfico de Línea) y la distribución de gastos por categoría (Gráfico de Pastel) utilizando la librería HelloCharts.
* **Conversión de Divisas:** Herramienta de conversión para registrar transacciones en moneda extranjera, utilizando tasas de cambio almacenadas localmente.
* **Filtros de Historial:** Funcionalidad para filtrar estadísticas y resúmenes por periodo (Ciclo Actual, Mes Anterior, Últimos 3 Meses).

---

## 🛠️ Tecnologías y Arquitectura

El proyecto se desarrolló utilizando un enfoque de arquitectura modular simple, separando la lógica de la persistencia y la presentación.

### Stack Tecnológico

* **Lenguaje:** Java
* **Plataforma:** Android Nativo
* **Persistencia:** SQLite (Manejado por la clase `DBManager`) y SharedPreferences (`ConfigManager`).
* **Librerías Clave:** `lecho.lib.hellocharts` para la visualización de datos.

### Componentes Clave

* **`DBManager`**: Capa encargada de todas las operaciones CRUD y las consultas complejas de resumen/historial (ej: `getDailyBalanceHistory`).
* **`ConfigManager`**: Gestiona la configuración del usuario (moneda base, día de inicio de ciclo, presupuesto, tasas de cambio).
* **`TransactionFormActivity`**: Contiene la lógica para el registro de transacciones, la conversión local de divisas, y el **disparo de las alertas de presupuesto**.

---

## 🚀 Instalación y Ejecución

Sigue estos pasos para clonar y ejecutar el proyecto en tu entorno de desarrollo.

### 1. Requisitos

* **Android Studio** (Recomendado)
* **SDK de Android** (Versión Mínima: API 21, Versión Objetivo: API 33+)
* **Java Development Kit (JDK) 11 o superior**

### 2. Clonar el Repositorio

Abre tu terminal y ejecuta el siguiente comando:

```bash
git clone [https://github.com/LeonelArellanoMontalvo/MoneyTracker.git](https://github.com/LeonelArellanoMontalvo/MoneyTracker.git)