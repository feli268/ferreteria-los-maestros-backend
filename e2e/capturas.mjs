// Recorrido de extremo a extremo con un navegador real (Playwright):
// frontend (React) + backend (Spring Boot) + MySQL funcionando juntos.
//
// Lo ejecuta el flujo de GitHub Actions "Evidencias" (.github/workflows/e2e.yml) y deja en la carpeta
// "evidencias/" los pantallazos numerados y los registros de las llamadas HTTP reales.
// Nada de lo que se guarda aquí está simulado: son las pantallas y las respuestas del sistema en ejecución.
//
// Variables: FRONT_URL (5173), API_URL (8080), OUT_DIR (evidencias), BACKEND_PID (para el paso "servidor caído").
import fs from 'node:fs'
import path from 'node:path'

let chromium
try {
  ;({ chromium } = await import('playwright'))
} catch {
  const { createRequire } = await import('node:module')
  ;({ chromium } = createRequire('/opt/npm-tools/node_modules/')('playwright'))
}

const FRONT = (process.env.FRONT_URL ?? 'http://localhost:5173').replace(/\/$/, '')
const API = (process.env.API_URL ?? 'http://localhost:8080').replace(/\/$/, '')
const OUT = process.env.OUT_DIR ?? 'evidencias'
const SHOTS = path.join(OUT, 'capturas')
fs.mkdirSync(SHOTS, { recursive: true })

const resumen = []
const llamadas = [] // todas las llamadas del frontend al backend, tal como ocurrieron
let escenario = ''

const paso = async (descripcion, fn) => {
  try {
    await fn()
    resumen.push({ escenario, paso: descripcion, ok: true })
    console.log('  ✓', descripcion)
  } catch (e) {
    resumen.push({ escenario, paso: descripcion, ok: false, error: String(e.message).split('\n')[0] })
    console.log('  ✗', descripcion, '→', String(e.message).split('\n')[0])
  }
}
// RUN válido (módulo 11) a partir del cuerpo, con puntos y guion: runValido(15000000) → "15.000.000-9".
const runValido = (cuerpo) => {
  const digitos = String(cuerpo).split('').reverse()
  const suma = digitos.reduce((acc, d, i) => acc + Number(d) * (2 + (i % 6)), 0)
  const resto = 11 - (suma % 11)
  const dv = resto === 11 ? '0' : resto === 10 ? 'K' : String(resto)
  return String(cuerpo).replace(/\B(?=(\d{3})+(?!\d))/g, '.') + '-' + dv
}
const esperar = (cond, msg) => {
  if (!cond) throw new Error(msg)
}

const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH || undefined })

async function nuevaPagina() {
  const ctx = await browser.newContext({ viewport: { width: 1366, height: 800 }, locale: 'es-CL' })
  const page = await ctx.newPage()
  page.on('response', (r) => {
    if (!r.url().startsWith(API + '/api/')) return
    const u = new URL(r.url())
    llamadas.push({
      escenario,
      metodo: r.request().method(),
      ruta: u.pathname,
      estado: r.status(),
      conToken: Boolean(r.request().headers().authorization),
    })
  })
  return { ctx, page }
}

// conAviso = true: se deja el aviso emergente (toast) a la vista porque es parte de la evidencia (p. ej. un error 409).
const foto = async (page, nombre, completa = false, conAviso = false) => {
  if (conAviso) {
    // El aviso entra con una animación: se espera a que esté completo.
    await page.locator('.toast.show').first().waitFor({ timeout: 5000 }).catch(() => {})
    await page.waitForTimeout(800)
  } else {
    // Si no es evidencia, se espera a que se cierren los avisos emergentes para que no tapen la pantalla.
    await page.locator('.toast').first().waitFor({ state: 'detached', timeout: 8000 }).catch(() => {})
  }
  await page.waitForTimeout(400) // termina cualquier animación (p. ej. cierre de una ventana de confirmación)
  // Vuelve al inicio de la página (y de cualquier panel con scroll propio); no cambia el contenido.
  await page
    .evaluate(() => {
      window.scrollTo({ top: 0, left: 0, behavior: 'instant' })
      document.querySelectorAll('*').forEach((e) => {
        if (e.scrollTop) e.scrollTop = 0
      })
    })
    .catch(() => {})
  await page.waitForTimeout(300)
  await page.screenshot({ path: path.join(SHOTS, `${nombre}.png`), fullPage: completa })
}
const ver = (page, texto, ms = 8000) => page.getByText(texto).first().waitFor({ timeout: ms })
const verRol = (page, rol, nombre, ms = 8000) => page.getByRole(rol, { name: nombre }).first().waitFor({ timeout: ms })

async function iniciarSesion(page, correo, clave) {
  await page.goto(FRONT + '/login')
  await page.getByLabel(/^Correo/).fill(correo)
  await page.getByLabel(/^Contraseña/).fill(clave)
  await page.getByRole('button', { name: 'Iniciar sesión' }).click()
}

// ---------------------------------------------------------------- 1. Tienda (visitante)
escenario = 'tienda'
console.log('\n== Tienda (visitante sin sesión) ==')
{
  const { ctx, page } = await nuevaPagina()
  await paso('Inicio', async () => {
    await page.goto(FRONT + '/')
    await ver(page, 'Compra por categoría')
    await foto(page, '01-tienda-inicio')
  })
  await paso('Catálogo con filtro por texto', async () => {
    await page.goto(FRONT + '/productos')
    await page.locator('[data-testid^="producto-"]').first().waitFor()
    await page.locator('#filtro-texto').fill('cemento')
    await page.waitForFunction(() => document.querySelectorAll('[data-testid^="producto-"]').length === 2)
    await foto(page, '02-tienda-catalogo-filtro')
  })
  await paso('Detalle de producto', async () => {
    await page.goto(FRONT + '/productos/HE001')
    await verRol(page, 'heading', /Taladro/)
    await foto(page, '03-tienda-detalle-producto')
  })
  await paso('Carrito con cupón', async () => {
    await page.goto(FRONT + '/productos/MC001')
    await page.getByRole('button', { name: 'Agregar al carrito' }).click()
    await page.goto(FRONT + '/carrito')
    await page.locator('#cupon').fill('contratista10')
    await page.getByRole('button', { name: 'Aplicar' }).click()
    await ver(page, 'CONTRATISTA10')
    await foto(page, '04-tienda-carrito-cupon')
  })
  await paso('Checkout con errores de validación', async () => {
    await page.getByRole('button', { name: 'Ir a pagar' }).click()
    await page.waitForURL(/checkout/)
    await page.getByRole('button', { name: 'Pagar ahora' }).click()
    await ver(page, 'Revisa los campos marcados en rojo.')
    await foto(page, '05-tienda-checkout-errores', true)
  })
  let numeroOrden = ''
  await paso('Compra exitosa (pago aprobado)', async () => {
    // Se recarga la página para que el aviso de errores del intento anterior no aparezca en la captura con los datos completos.
    await page.reload()
    await page.getByLabel(/^Nombre/).waitFor()
    await page.getByLabel(/^Nombre/).fill('Ana')
    await page.getByLabel(/^Apellidos/).fill('Pérez')
    await page.getByLabel(/^Correo/).fill('ana.perez@gmail.com')
    await page.getByLabel(/^Calle/).fill('Los Aromos 123')
    await page.getByLabel(/^Región/).selectOption('Región de Coquimbo')
    await page.getByLabel(/^Comuna/).selectOption('La Serena')
    await foto(page, '06-tienda-checkout-lleno', true)
    await page.getByRole('button', { name: 'Pagar ahora' }).click()
    await page.waitForURL(/compra-exitosa/, { timeout: 15000 })
    await ver(page, '¡Compra realizada con éxito!')
    numeroOrden = page.url().split('/').pop()
    esperar(/^\d{8}-\d{3}$/.test(numeroOrden), `número de orden inesperado: ${numeroOrden}`)
    await foto(page, '07-tienda-compra-exitosa', true)
  })
  await paso('El stock se descuenta después de pagar', async () => {
    await page.goto(FRONT + '/productos/MC001')
    await ver(page, /Disponible: 79 un\./)
    await foto(page, '08-tienda-stock-descontado')
  })
  await paso('Compra fallida (pago rechazado)', async () => {
    await page.goto(FRONT + '/productos/HE003')
    await page.getByRole('button', { name: 'Agregar al carrito' }).click()
    await page.goto(FRONT + '/checkout')
    await page.getByLabel(/^Nombre/).fill('Luis')
    await page.getByLabel(/^Apellidos/).fill('Gómez')
    await page.getByLabel(/^Correo/).fill('luis.gomez@duoc.cl')
    await page.getByLabel(/^Calle/).fill('Calle 1')
    await page.getByLabel(/^Región/).selectOption('Región de Valparaíso')
    await page.getByLabel(/^Comuna/).selectOption('Quilpué')
    await page.locator('#paymentMethod-tarjeta-rechazada').check()
    await page.getByRole('button', { name: 'Pagar ahora' }).click()
    await page.waitForURL(/compra-fallida/, { timeout: 15000 })
    await ver(page, 'VOLVER A REALIZAR EL PAGO')
    await foto(page, '09-tienda-compra-fallida', true)
  })
  await ctx.close()
}

// ---------------------------------------------------------------- 2. Cuenta del cliente
escenario = 'cliente'
console.log('\n== Cliente: registro, ingreso y acceso al panel ==')
{
  const { ctx, page } = await nuevaPagina()
  await paso('Formulario de registro con datos', async () => {
    await page.goto(FRONT + '/registro')
    await page.getByLabel(/^RUN/).fill(runValido(10000000))
    await page.getByLabel(/^Nombre/).fill('Nuevo')
    await page.getByLabel(/^Apellidos/).fill('Cliente')
    await page.getByLabel(/^Correo/).fill('nuevo.cliente@gmail.com')
    await page.getByLabel(/^Contraseña/).fill('clave1')
    await page.getByLabel(/^Confirmar/).fill('clave1')
    await page.getByLabel(/^Región/).selectOption('Región de Valparaíso')
    await page.getByLabel(/^Comuna/).selectOption('Quilpué')
    await page.getByLabel(/^Dirección/).fill('Calle 1 #123')
    await foto(page, '10-cliente-registro', true)
  })
  await paso('Registro correcto lleva al inicio de sesión', async () => {
    await page.getByRole('button', { name: 'Crear cuenta' }).click()
    await verRol(page, 'heading', 'Iniciar sesión')
    await foto(page, '11-cliente-registro-ok')
  })
  await paso('Registrar el mismo correo otra vez muestra el error del backend', async () => {
    await page.goto(FRONT + '/registro')
    await page.getByLabel(/^RUN/).fill(runValido(15000000))
    await page.getByLabel(/^Nombre/).fill('Repetido')
    await page.getByLabel(/^Apellidos/).fill('Cliente')
    await page.getByLabel(/^Correo/).fill('nuevo.cliente@gmail.com')
    await page.getByLabel(/^Contraseña/).fill('clave1')
    await page.getByLabel(/^Confirmar/).fill('clave1')
    await page.getByLabel(/^Región/).selectOption('Región de Valparaíso')
    await page.getByLabel(/^Comuna/).selectOption('Quilpué')
    await page.getByLabel(/^Dirección/).fill('Calle 2 #45')
    await page.getByRole('button', { name: 'Crear cuenta' }).click()
    await ver(page, 'Este correo ya está registrado.')
    await foto(page, '12-cliente-registro-correo-repetido', true)
  })
  await paso('Ingreso con clave incorrecta', async () => {
    await iniciarSesion(page, 'nuevo.cliente@gmail.com', 'incorrecta')
    await ver(page, 'Correo o contraseña incorrectos.')
    await foto(page, '13-cliente-login-error')
  })
  await paso('Ingreso correcto del cliente', async () => {
    await page.getByLabel(/^Contraseña/).fill('clave1')
    await page.getByRole('button', { name: 'Iniciar sesión' }).click()
    await ver(page, 'Hola, Nuevo')
    await foto(page, '14-cliente-sesion-iniciada')
  })
  await paso('El cliente no puede entrar al panel', async () => {
    await page.goto(FRONT + '/admin')
    await ver(page, 'Acceso restringido')
    await foto(page, '15-cliente-panel-restringido')
  })
  await ctx.close()
}

// ---------------------------------------------------------------- 3. Administrador
escenario = 'administrador'
console.log('\n== Administrador ==')
{
  const { ctx, page } = await nuevaPagina()
  await paso('Pantalla de inicio de sesión', async () => {
    await page.goto(FRONT + '/login')
    await page.getByLabel(/^Correo/).fill('admin@duoc.cl')
    await page.getByLabel(/^Contraseña/).fill('admin123')
    await foto(page, '20-admin-login')
  })
  await paso('Ingreso del administrador y dashboard', async () => {
    await page.getByRole('button', { name: 'Iniciar sesión' }).click()
    await verRol(page, 'heading', 'Dashboard')
    await foto(page, '21-admin-dashboard')
  })
  await paso('Lista de productos', async () => {
    await page.goto(FRONT + '/admin/productos')
    await verRol(page, 'heading', 'Productos')
    await page.getByRole('row').nth(1).waitFor()
    await foto(page, '22-admin-productos-lista')
  })
  await paso('Crear un producto', async () => {
    await page.goto(FRONT + '/admin/productos/nuevo')
    await page.getByLabel(/^Código/).fill('tst001')
    await page.getByLabel(/^Nombre/).fill('Producto de prueba')
    await page.getByLabel(/^Categoría/).selectOption({ index: 1 })
    await page.getByLabel(/^Precio/).fill('2990')
    await page.getByLabel(/^Stock(?! crítico)/).fill('20')
    await page.getByLabel(/^Stock crítico/).fill('5')
    await foto(page, '23-admin-producto-nuevo', true)
    await page.getByRole('button', { name: 'Crear producto' }).click()
    await ver(page, 'Producto de prueba')
    // El producto nuevo queda al final de la lista: se busca por su código para que se vea en la captura.
    await page.getByPlaceholder('Código, nombre o marca').fill('tst001')
    await page.getByRole('row').nth(2).waitFor({ state: 'detached', timeout: 8000 })
    await foto(page, '24-admin-producto-creado')
  })
  await paso('Crear con un código repetido muestra el error del backend', async () => {
    await page.goto(FRONT + '/admin/productos/nuevo')
    await page.getByLabel(/^Código/).fill('tst001')
    await page.getByLabel(/^Nombre/).fill('Producto repetido')
    await page.getByLabel(/^Categoría/).selectOption({ index: 1 })
    await page.getByLabel(/^Precio/).fill('1000')
    await page.getByLabel(/^Stock(?! crítico)/).fill('1')
    await page.getByLabel(/^Stock crítico/).fill('1')
    await page.getByRole('button', { name: 'Crear producto' }).click()
    await ver(page, 'Ya existe un producto con este código.')
    await foto(page, '25-admin-producto-codigo-repetido', true)
  })
  await paso('Editar el precio de un producto', async () => {
    await page.goto(FRONT + '/admin/productos')
    await page.getByRole('link', { name: 'Editar Producto de prueba' }).click()
    const precio = page.getByLabel(/^Precio/)
    await precio.waitFor()
    await precio.fill('3490')
    await foto(page, '26-admin-producto-editar', true)
    await page.getByRole('button', { name: 'Guardar cambios' }).click()
    await ver(page, '$3.490')
    await page.getByPlaceholder('Código, nombre o marca').fill('tst001')
    await page.getByRole('row').nth(2).waitFor({ state: 'detached', timeout: 8000 })
    await foto(page, '27-admin-producto-editado')
  })
  await paso('Un producto con ventas no se puede eliminar (409)', async () => {
    await page.goto(FRONT + '/admin/productos')
    await page.getByRole('button', { name: 'Eliminar Rodillo profesional 23 cm' }).click()
    await page.getByRole('button', { name: 'Sí, eliminar' }).click()
    await ver(page, /ventas registradas/)
    await foto(page, '28-admin-producto-con-ventas-409', false, true)
  })
  await paso('Eliminar el producto de prueba', async () => {
    await page.goto(FRONT + '/admin/productos')
    await page.getByRole('button', { name: 'Eliminar Producto de prueba' }).click()
    await foto(page, '29-admin-eliminar-confirmacion')
    await page.getByRole('button', { name: 'Sí, eliminar' }).click()
    await page.getByText('Producto de prueba').first().waitFor({ state: 'detached', timeout: 8000 })
    // Se busca el código eliminado para dejar a la vista que ya no existe.
    await page.getByPlaceholder('Código, nombre o marca').fill('tst001')
    await foto(page, '30-admin-producto-eliminado')
  })
  await paso('Detalle de un producto', async () => {
    await page.goto(FRONT + '/admin/productos/MC002')
    await verRol(page, 'heading', /Cemento Melón/)
    await foto(page, '31-admin-producto-detalle')
  })
  await paso('Productos con stock crítico y reporte de inventario', async () => {
    await page.goto(FRONT + '/admin/productos/criticos')
    await verRol(page, 'heading', /crítico/i)
    await foto(page, '32-admin-stock-critico')
    await page.goto(FRONT + '/admin/productos/reportes')
    await verRol(page, 'heading', /Reporte/i)
    await foto(page, '33-admin-reporte-inventario')
  })
  await paso('Categorías: lista y alta', async () => {
    await page.goto(FRONT + '/admin/categorias')
    await verRol(page, 'heading', 'Categorías')
    await foto(page, '34-admin-categorias-lista')
    await page.goto(FRONT + '/admin/categorias/nueva')
    await page.getByLabel(/^Nombre/).fill('Jardinería')
    await page.getByRole('button', { name: 'Crear categoría' }).click()
    await ver(page, 'Jardinería')
    await foto(page, '35-admin-categoria-creada')
  })
  await paso('Una categoría con productos no se puede eliminar (409)', async () => {
    const boton = page.getByRole('button', { name: /^Eliminar Herramientas/ })
    await boton.click()
    await page.getByRole('button', { name: 'Sí, eliminar' }).click()
    await ver(page, /productos/i, 8000)
    await foto(page, '36-admin-categoria-con-productos-409', false, true)
  })
  await paso('Eliminar la categoría de prueba', async () => {
    await page.goto(FRONT + '/admin/categorias')
    await page.getByRole('button', { name: /^Eliminar Jardinería/ }).click()
    await page.getByRole('button', { name: 'Sí, eliminar' }).click()
    await page.getByText('Jardinería').first().waitFor({ state: 'detached', timeout: 8000 })
  })
  await paso('Usuarios: lista y alta de un vendedor', async () => {
    await page.goto(FRONT + '/admin/usuarios')
    await verRol(page, 'heading', 'Usuarios')
    await page.getByRole('row').nth(1).waitFor()
    await foto(page, '37-admin-usuarios-lista')
    await page.goto(FRONT + '/admin/usuarios/nuevo')
    await page.getByLabel(/^RUN/).fill(runValido(17654321))
    await page.getByLabel(/^Rol/).selectOption('Vendedor')
    await page.getByLabel(/^Nombre/).fill('Pedro')
    await page.getByLabel(/^Apellidos/).fill('Soto Mena')
    await page.getByLabel(/^Correo/).fill('pedro.soto@duoc.cl')
    await page.getByLabel(/^Contraseña/).fill('abcd')
    await page.getByLabel(/^Confirmar/).fill('abcd')
    await page.getByLabel(/^Región/).selectOption('Región de Coquimbo')
    await page.getByLabel(/^Comuna/).selectOption('Ovalle')
    await page.getByLabel(/^Dirección/).fill('Calle 5 #100')
    await foto(page, '38-admin-usuario-nuevo', true)
    await page.getByRole('button', { name: 'Guardar usuario' }).click()
    await ver(page, 'pedro.soto@duoc.cl')
    await foto(page, '39-admin-usuario-creado')
  })
  await paso('Detalle de un usuario', async () => {
    await page.goto(FRONT + '/admin/usuarios/222222222')
    await ver(page, 'vendedor@profesor.duoc.cl')
    await foto(page, '39b-admin-usuario-detalle')
  })
  await paso('Órdenes: lista y detalle', async () => {
    await page.goto(FRONT + '/admin/ordenes')
    await verRol(page, 'heading', 'Órdenes')
    await page.getByRole('row').nth(1).waitFor()
    await foto(page, '40-admin-ordenes-lista')
    await page.getByRole('link', { name: /20261008-001/ }).first().click()
    await verRol(page, 'heading', 'Orden 20261008-001')
    await foto(page, '41-admin-orden-detalle', true)
  })
  await paso('Reportes de ventas', async () => {
    await page.goto(FRONT + '/admin/reportes')
    await verRol(page, 'heading', /Reporte de ventas/)
    await foto(page, '42-admin-reportes', true)
  })
  await paso('Mi perfil', async () => {
    await page.goto(FRONT + '/admin/perfil')
    await page.getByLabel(/^Dirección/).waitFor()
    await foto(page, '43-admin-perfil', true)
  })
  await ctx.close()
}

// ---------------------------------------------------------------- 4. Vendedor
escenario = 'vendedor'
console.log('\n== Vendedor ==')
{
  const { ctx, page } = await nuevaPagina()
  await paso('Ingreso del vendedor: va directo a la lista de productos', async () => {
    await iniciarSesion(page, 'vendedor@profesor.duoc.cl', 'vende123')
    await verRol(page, 'heading', 'Productos')
    await page.getByRole('row').nth(1).waitFor()
    await foto(page, '50-vendedor-productos-lista')
  })
  await paso('El menú del vendedor solo tiene Productos y Órdenes', async () => {
    const menu = page.getByRole('complementary', { name: 'Menú de administración' })
    const enlaces = await menu.getByRole('link').allInnerTexts()
    const texto = enlaces.join('|')
    esperar(/Órdenes/.test(texto) && /Productos/.test(texto), `menú inesperado: ${texto}`)
    esperar(!/Usuarios|Categorías|Reportes|Dashboard|perfil/i.test(texto), `el menú muestra opciones de más: ${texto}`)
  })
  await paso('Detalle de producto (solo lectura)', async () => {
    await page.getByRole('link', { name: /^Ver detalle de / }).first().click()
    await ver(page, /^Código /)
    await foto(page, '51-vendedor-producto-detalle')
  })
  await paso('Lista y detalle de órdenes', async () => {
    await page.goto(FRONT + '/admin/ordenes')
    await verRol(page, 'heading', 'Órdenes')
    await page.getByRole('row').nth(1).waitFor()
    await foto(page, '52-vendedor-ordenes-lista')
    await page.getByRole('link', { name: /20261008-001/ }).first().click()
    await verRol(page, 'heading', 'Orden 20261008-001')
    await foto(page, '53-vendedor-orden-detalle', true)
  })
  await paso('Las demás pantallas quedan bloqueadas (usuarios y crear producto)', async () => {
    await page.goto(FRONT + '/admin/usuarios')
    await ver(page, 'Acceso restringido')
    await foto(page, '54-vendedor-usuarios-restringido')
    await page.goto(FRONT + '/admin/productos/nuevo')
    await ver(page, 'Acceso restringido')
  })
  await ctx.close()
}

// ---------------------------------------------------------------- 4b. Diseño responsivo (teléfono)
escenario = 'movil'
console.log('\n== Teléfono (390 x 844) ==')
{
  const ctx = await browser.newContext({ viewport: { width: 390, height: 844 }, locale: 'es-CL', deviceScaleFactor: 2 })
  const page = await ctx.newPage()
  await paso('Inicio y catálogo en pantalla de teléfono', async () => {
    await page.goto(FRONT + '/')
    await ver(page, 'Compra por categoría')
    await foto(page, '80-movil-inicio')
    await page.goto(FRONT + '/productos')
    await page.locator('[data-testid^="producto-"]').first().waitFor()
    await foto(page, '81-movil-catalogo')
  })
  await paso('Panel del administrador en pantalla de teléfono', async () => {
    await iniciarSesion(page, 'admin@duoc.cl', 'admin123')
    await verRol(page, 'heading', 'Dashboard')
    await page.goto(FRONT + '/admin/productos')
    await verRol(page, 'heading', 'Productos')
    await foto(page, '82-movil-admin-productos')
  })
  await ctx.close()
}

// ---------------------------------------------------------------- 5. Seguridad de la API (respuestas reales)
escenario = 'seguridad-api'
console.log('\n== Seguridad de la API ==')
const pruebasApi = []
const ejemplos = [] // solicitudes y respuestas reales (resumidas) para el documento de APIs
{
  const llamar = async (descripcion, metodo, ruta, { token, cuerpo, esperado } = {}) => {
    const r = await fetch(API + '/api/v1' + ruta, {
      method: metodo,
      headers: { Accept: 'application/json', ...(cuerpo ? { 'Content-Type': 'application/json' } : {}), ...(token ? { Authorization: `Bearer ${token}` } : {}) },
      body: cuerpo ? JSON.stringify(cuerpo) : undefined,
    })
    const texto = await r.text()
    let json = null
    try { json = texto ? JSON.parse(texto) : null } catch { /* sin JSON */ }
    const mensaje = json?.message ?? (Array.isArray(json) ? `${json.length} elementos` : json?.number ? `boleta ${json.number}` : json?.id && json?.name ? `producto ${json.id}` : json?.token ? 'token JWT entregado' : '')
    pruebasApi.push({ descripcion, metodo, ruta: '/api/v1' + ruta, token: token ? 'Sí' : 'No', esperado, estado: r.status, mensaje })
    const resumir = (v) => {
      if (Array.isArray(v)) return v.length > 1 ? [resumir(v[0]), `… (${v.length - 1} más)`] : v.map(resumir)
      if (v && typeof v === 'object') return Object.fromEntries(Object.entries(v).map(([k, x]) => [k, k === 'token' && typeof x === 'string' ? x.slice(0, 24) + '…' : resumir(x)]))
      return v
    }
    ejemplos.push({ descripcion, metodo, ruta: '/api/v1' + ruta, solicitud: cuerpo ?? null, estado: r.status, respuesta: resumir(json) })
    return { status: r.status, json }
  }
  const sesion = async (correo, password) => (await llamar(`Login de ${correo}`, 'POST', '/auth/login', { cuerpo: { email: correo, password }, esperado: 200 })).json?.token

  await paso('Pruebas de acceso por rol', async () => {
    await llamar('Catálogo público, sin token', 'GET', '/productos', { esperado: 200 })
    await llamar('Categorías, sin token', 'GET', '/categorias', { esperado: 200 })
    await llamar('Detalle de un producto, sin token', 'GET', '/productos/HE001', { esperado: 200 })
    await llamar('Producto inexistente', 'GET', '/productos/NOEXISTE', { esperado: 404 })
    await llamar('Usuarios sin token', 'GET', '/usuarios', { esperado: 401 })
    await llamar('Token inválido en órdenes', 'GET', '/boletas', { token: 'token.invalido.123', esperado: 401 })
    const cliente = await sesion('contratista@gmail.com', 'cliente1')
    await llamar('Cliente intenta listar usuarios', 'GET', '/usuarios', { token: cliente, esperado: 403 })
    await llamar('Cliente intenta listar órdenes', 'GET', '/boletas', { token: cliente, esperado: 403 })
    const vendedor = await sesion('vendedor@profesor.duoc.cl', 'vende123')
    await llamar('Vendedor lista órdenes', 'GET', '/boletas', { token: vendedor, esperado: 200 })
    await llamar('Vendedor ve el detalle de una orden', 'GET', '/boletas/20261008-001', { token: vendedor, esperado: 200 })
    await llamar('Vendedor intenta crear un producto', 'POST', '/productos', { token: vendedor, cuerpo: { id: 'ZZ001', name: 'X' }, esperado: 403 })
    await llamar('Vendedor intenta listar usuarios', 'GET', '/usuarios', { token: vendedor, esperado: 403 })
    const admin = await sesion('admin@duoc.cl', 'admin123')
    await llamar('Administrador lista usuarios', 'GET', '/usuarios', { token: admin, esperado: 200 })
    await llamar('Producto con datos inválidos', 'POST', '/productos', { token: admin, cuerpo: { id: '', name: '' }, esperado: 400 })
    await llamar('Producto con código repetido', 'POST', '/productos', { token: admin, esperado: 409,
      cuerpo: { id: 'MC001', name: 'Repetido', categoryId: 'mat-construccion', price: 1000, discountPercent: 0, stock: 1, criticalStock: 1 } })
    await llamar('Login con clave incorrecta', 'POST', '/auth/login', { cuerpo: { email: 'admin@duoc.cl', password: 'mala' }, esperado: 401 })
    const formulario = { name: 'A', lastname: 'B', email: 'a@gmail.com', street: 'Calle 1', region: 'Región de Coquimbo', comuna: 'La Serena', deliveryId: 'despacho', paymentMethod: 'tarjeta' }
    await llamar('Compra con más unidades que el stock', 'POST', '/boletas', { esperado: 400,
      cuerpo: { form: formulario, items: [{ id: 'MC001', qty: 99999 }] } })
    await llamar('Compra con un producto inexistente', 'POST', '/boletas', { esperado: 400,
      cuerpo: { form: formulario, items: [{ id: 'NOEXISTE', qty: 1 }] } })
    await llamar('Ruta inexistente con sesión', 'GET', '/no-existe', { token: admin, esperado: 404 })
    await llamar('Datos del usuario con sesión (/auth/me)', 'GET', '/auth/me', { token: admin, esperado: 200 })
    await llamar('Compra aprobada de un invitado', 'POST', '/boletas', { esperado: 201,
      cuerpo: { form: formulario, items: [{ id: 'MC005', qty: 2 }], couponCode: 'MAESTRO10' } })
    await llamar('Compra rechazada por el medio de pago', 'POST', '/boletas', { esperado: 201,
      cuerpo: { form: { ...formulario, paymentMethod: 'tarjeta-rechazada' }, items: [{ id: 'MC005', qty: 1 }] } })
    const fallos = pruebasApi.filter((p) => p.esperado !== p.estado)
    esperar(fallos.length === 0, 'respuestas distintas a las esperadas: ' + fallos.map((f) => `${f.descripcion} (${f.estado})`).join('; '))
  })

  // Tabla HTML con las respuestas reales → pantallazo
  const filas = pruebasApi
    .map(
      (p) => `<tr><td>${p.descripcion}</td><td><b>${p.metodo}</b> ${p.ruta}</td><td>${p.token}</td><td class="n">${p.estado}</td><td>${p.mensaje ?? ''}</td></tr>`,
    )
    .join('')
  const html = `<!doctype html><meta charset="utf-8"><style>
    body{font:14px/1.4 system-ui,sans-serif;margin:16px;color:#111}h1{font-size:18px;margin:0 0 8px}
    table{border-collapse:collapse;width:100%}th,td{border:1px solid #888;padding:5px 8px;text-align:left;vertical-align:top}
    th{background:#eee}.n{text-align:center;font-weight:700}</style>
    <h1>Respuestas reales de la API (${new Date().toISOString().slice(0, 10)})</h1>
    <table><tr><th>Prueba</th><th>Solicitud</th><th>Con token</th><th>Código HTTP</th><th>Mensaje de la respuesta</th></tr>${filas}</table>`
  fs.writeFileSync(path.join(OUT, 'seguridad-api.html'), html)
  fs.writeFileSync(path.join(OUT, 'seguridad-api.json'), JSON.stringify(pruebasApi, null, 2))
  fs.writeFileSync(path.join(OUT, 'ejemplos-api.json'), JSON.stringify(ejemplos, null, 2))
  const { ctx, page } = await nuevaPagina()
  await paso('Captura de la tabla de respuestas', async () => {
    await page.setViewportSize({ width: 1366, height: 800 })
    await page.setContent(html)
    await foto(page, '60-api-seguridad-por-rol', true)
  })
  await ctx.close()
}

// ---------------------------------------------------------------- 6. Swagger
escenario = 'swagger'
console.log('\n== Swagger ==')
{
  const { ctx, page } = await nuevaPagina()
  const loginBloque = page.locator('.opblock-post', { has: page.locator('[data-path="/api/v1/auth/login"]') }).first()
  await paso('Swagger UI con todos los endpoints', async () => {
    await page.goto(API + '/swagger-ui.html')
    await page.locator('.opblock-summary').first().waitFor({ timeout: 20000 })
    await foto(page, '61-swagger-endpoints', true)
  })
  await paso('Detalle de un endpoint en Swagger', async () => {
    await loginBloque.locator('.opblock-summary').click()
    await page.waitForTimeout(500)
    await loginBloque.screenshot({ path: path.join(SHOTS, '62-swagger-login-detalle.png') })
  })
  await paso('Probar POST /auth/login desde Swagger (Try it out → Execute)', async () => {
    await page.getByRole('button', { name: 'Try it out' }).first().click()
    await page.locator('.opblock-body textarea').first().waitFor()
    await page.locator('.opblock-body textarea').first().fill(JSON.stringify({ email: 'admin@duoc.cl', password: 'admin123' }, null, 2))
    await page.getByRole('button', { name: 'Execute' }).first().click()
    await page.locator('.live-responses-table .response-col_status', { hasText: '200' }).first().waitFor({ timeout: 15000 })
    await loginBloque.screenshot({ path: path.join(SHOTS, '63-swagger-login-ejecutado.png') })
  })
  await paso('Autorizar con el token y probar GET /usuarios desde Swagger', async () => {
    const respuesta = await page.locator('.live-responses-table .microlight').first().innerText()
    const token = JSON.parse(respuesta).token
    esperar(Boolean(token), 'la respuesta del login no trae token')
    await page.getByRole('button', { name: 'Authorize' }).first().click()
    await page.locator('.auth-container input[type="text"]').first().fill(token)
    await page.locator('.auth-btn-wrapper button.authorize').first().click()
    await page.locator('.auth-btn-wrapper button.btn-done').first().click()
    const bloque = page.locator('.opblock-get', { has: page.locator('[data-path="/api/v1/usuarios"]') }).first()
    await bloque.locator('.opblock-summary').click()
    await bloque.getByRole('button', { name: 'Try it out' }).click()
    await bloque.getByRole('button', { name: 'Execute' }).click()
    await bloque.locator('.live-responses-table .response-col_status', { hasText: '200' }).first().waitFor({ timeout: 15000 })
    await bloque.screenshot({ path: path.join(SHOTS, '64-swagger-usuarios-con-token.png') })
  })
  await paso('Esquema OpenAPI (JSON)', async () => {
    const r = await fetch(API + '/v3/api-docs')
    const j = await r.json()
    fs.writeFileSync(path.join(OUT, 'openapi.json'), JSON.stringify(j, null, 2))
    esperar(Object.keys(j.paths).length >= 10, 'el esquema debería tener al menos 10 rutas')
  })
  await ctx.close()
}

// ---------------------------------------------------------------- 7. Servidor caído
escenario = 'servidor-caido'
console.log('\n== Servidor caído ==')
if (process.env.BACKEND_PID) {
  process.kill(Number(process.env.BACKEND_PID))
  await new Promise((r) => setTimeout(r, 2500))
  const { ctx, page } = await nuevaPagina()
  await paso('El frontend avisa que no puede conectar', async () => {
    await page.goto(FRONT + '/')
    await ver(page, 'No pudimos cargar los datos', 15000)
    await foto(page, '70-servidor-caido')
  })
  await ctx.close()
} else {
  console.log('  (BACKEND_PID no definido: se omite el paso)')
}

await browser.close()

fs.writeFileSync(path.join(OUT, 'llamadas-http.json'), JSON.stringify(llamadas, null, 2))
fs.writeFileSync(path.join(OUT, 'resumen.json'), JSON.stringify(resumen, null, 2))
const malos = resumen.filter((r) => !r.ok)
console.log(`\n${resumen.length - malos.length}/${resumen.length} pasos correctos`)
if (malos.length) {
  console.log('Fallaron:\n' + malos.map((m) => ` - [${m.escenario}] ${m.paso}: ${m.error}`).join('\n'))
  process.exit(1)
}
