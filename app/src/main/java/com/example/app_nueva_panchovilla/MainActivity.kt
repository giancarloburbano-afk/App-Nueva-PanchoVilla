package com.example.app_nueva_panchovilla

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.app_nueva_panchovilla.data.local.PanchoVillaDatabase
import com.example.app_nueva_panchovilla.data.repository.TrabajoRepository
import com.example.app_nueva_panchovilla.data.repository.TrabajoViewModelFactory
import com.example.app_nueva_panchovilla.data.repository.fechaHoy
import com.example.app_nueva_panchovilla.model.Factura
import com.example.app_nueva_panchovilla.model.ItemCarrito
import com.example.app_nueva_panchovilla.model.Orden
import com.example.app_nueva_panchovilla.model.Pedido
import com.example.app_nueva_panchovilla.model.Rol
import com.example.app_nueva_panchovilla.model.Rutas
import com.example.app_nueva_panchovilla.model.Sombrero
import com.example.app_nueva_panchovilla.model.listaSombreros
import com.example.app_nueva_panchovilla.ui.screens.CantidadScreen
import com.example.app_nueva_panchovilla.ui.screens.CatalogoScreen
import com.example.app_nueva_panchovilla.ui.screens.CheckoutScreen
import com.example.app_nueva_panchovilla.ui.screens.DashboardScreen
import com.example.app_nueva_panchovilla.ui.screens.FacturaScreen
import com.example.app_nueva_panchovilla.ui.screens.FinanzasScreen
import com.example.app_nueva_panchovilla.ui.screens.LoginScreen
import com.example.app_nueva_panchovilla.ui.screens.PedidosApiScreen
import com.example.app_nueva_panchovilla.ui.screens.TrabajadorHomeScreen
import com.example.app_nueva_panchovilla.ui.screens.TrabajoScreen
import com.example.app_nueva_panchovilla.ui.theme.AppNuevaPanchoVillaTheme
import com.example.app_nueva_panchovilla.util.NotificacionClimaHelper
import com.example.app_nueva_panchovilla.viewmodel.ClimaViewModel
import com.example.app_nueva_panchovilla.viewmodel.PedidoViewModel
import com.example.app_nueva_panchovilla.viewmodel.TrabajoViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val RUTA_CLIMA = "clima"
private const val RUTA_FINANZAS = "finanzas"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = PanchoVillaDatabase.getDatabase(applicationContext)
        val repository = TrabajoRepository(database.trabajoDao())
        val factory = TrabajoViewModelFactory(repository)

        setContent {
            AppNuevaPanchoVillaTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val trabajoViewModel: TrabajoViewModel = viewModel(factory = factory)
                    AppRaiz(trabajoViewModel = trabajoViewModel)
                }
            }
        }
    }
}

/** Decide qué pantalla mostrar según la sesión: login, trabajador o jefe. */
@Composable
fun AppRaiz(trabajoViewModel: TrabajoViewModel) {
    val sesion by trabajoViewModel.sesion.collectAsState()
    val mensaje by trabajoViewModel.mensaje.collectAsState()

    when (sesion?.rol) {
        null -> {
            LoginScreen(
                mensaje = mensaje,
                onMensajeMostrado = { trabajoViewModel.limpiarMensaje() },
                onLoginJefe = { trabajoViewModel.loginJefe(it) },
                onLoginTrabajador = { trabajoViewModel.loginTrabajador(it) }
            )
        }

        Rol.TRABAJADOR -> {
            val trabajador by trabajoViewModel.trabajadorActual.collectAsState()
            val jornadaHoy by trabajoViewModel.jornadaHoy.collectAsState()
            val extraActiva by trabajoViewModel.extraActiva.collectAsState()
            val permisoActivo by trabajoViewModel.permisoActivo.collectAsState()

            TrabajadorHomeScreen(
                trabajador = trabajador,
                jornada = jornadaHoy,
                extraActiva = extraActiva,
                permisoActivo = permisoActivo,
                mensaje = mensaje,
                onMensajeMostrado = { trabajoViewModel.limpiarMensaje() },
                onMarcar = {
                    sesion?.trabajadorId?.let { trabajoViewModel.marcarSiguiente(it) }
                },
                onIniciarExtra = {
                    sesion?.trabajadorId?.let { trabajoViewModel.iniciarExtra(it) }
                },
                onFinalizarExtra = {
                    sesion?.trabajadorId?.let { trabajoViewModel.finalizarExtra(it) }
                },
                onIniciarPermiso = { motivo ->
                    sesion?.trabajadorId?.let { trabajoViewModel.iniciarPermiso(it, motivo) }
                },
                onFinalizarPermiso = {
                    sesion?.trabajadorId?.let { trabajoViewModel.finalizarPermiso(it) }
                },
                onCerrarSesion = { trabajoViewModel.cerrarSesion() }
            )
        }

        Rol.JEFE -> {
            PanchoVillaApp(
                trabajoViewModel = trabajoViewModel,
                mensaje = mensaje,
                onMensajeMostrado = { trabajoViewModel.limpiarMensaje() },
                onCerrarSesion = { trabajoViewModel.cerrarSesion() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanchoVillaApp(
    trabajoViewModel: TrabajoViewModel,
    mensaje: String?,
    onMensajeMostrado: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }

    val climaViewModel: ClimaViewModel = viewModel()
    val climaActual by climaViewModel.climaActual.collectAsState()
    val climaCargando by climaViewModel.cargando.collectAsState()
    val errorClima by climaViewModel.errorClima.collectAsState()

    val pedidoViewModel: PedidoViewModel = viewModel()
    val pedidosRemotos by pedidoViewModel.pedidos.collectAsState()
    val pedidosCargando by pedidoViewModel.cargando.collectAsState()
    val pedidosOperando by pedidoViewModel.operando.collectAsState()
    val pedidosError by pedidoViewModel.error.collectAsState()
    val mensajePedido by pedidoViewModel.mensaje.collectAsState()

    LaunchedEffect(mensajePedido) {
        if (mensajePedido != null) {
            snackbarHostState.showSnackbar(mensajePedido!!)
            pedidoViewModel.limpiarMensaje()
        }
    }

    // Control de permiso y disparo único por episodio de lluvia
    var lluviaNotificada by remember { mutableStateOf(false) }
    var alertaPendiente by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    val permisoNotificacionesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        val pendiente = alertaPendiente
        if (concedido && pendiente != null) {
            NotificacionClimaHelper.mostrarAlertaLluvia(context, pendiente.first, pendiente.second)
        }
        alertaPendiente = null
    }

    fun dispararAlertaLluvia(temperatura: Double, lluviaMm: Double) {
        if (NotificacionClimaHelper.tienePermiso(context)) {
            NotificacionClimaHelper.mostrarAlertaLluvia(context, temperatura, lluviaMm)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            alertaPendiente = temperatura to lluviaMm
            permisoNotificacionesLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Solicita el permiso de notificaciones al entrar como Jefe y notifica si hay lluvia
    LaunchedEffect(Unit) {
        NotificacionClimaHelper.crearCanal(context)
        if (!NotificacionClimaHelper.tienePermiso(context) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            permisoNotificacionesLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(climaActual) {
        val clima = climaActual ?: return@LaunchedEffect
        if (clima.hayLluvia) {
            if (!lluviaNotificada) {
                lluviaNotificada = true
                dispararAlertaLluvia(clima.temperatura, clima.lluvia)
            }
        } else {
            lluviaNotificada = false
        }
    }

    // Datos persistentes en Room
    val trabajadores by trabajoViewModel.trabajadores.collectAsState()
    val gastos by trabajoViewModel.gastos.collectAsState()
    val reportesPago by trabajoViewModel.reportesPago.collectAsState()
    val prestamos by trabajoViewModel.prestamos.collectAsState()
    val saldosPrestamos by trabajoViewModel.saldosPrestamos.collectAsState()

    val ingresos = pedidosRemotos
        .filter { it.estado == "ENVIADO" }
        .sumOf { it.total }

    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            snackbarHostState.showSnackbar(mensaje)
            onMensajeMostrado()
        }
    }

    // Estado del catálogo y datos del cliente del pedido actual
    var busqueda by remember { mutableStateOf("") }
    var categoriaSeleccionada by remember { mutableStateOf("Todos") }
    var orden by remember { mutableStateOf(Orden.NINGUNO) }
    var nombreCliente by remember { mutableStateOf("") }
    var cedulaCliente by remember { mutableStateOf("") }
    var celularCliente by remember { mutableStateOf("") }
    var direccionCliente by remember { mutableStateOf("") }
    var ciudadCliente by remember { mutableStateOf("") }

    val carrito = remember { mutableStateListOf<ItemCarrito>() }
    val facturas = remember { mutableStateListOf<Factura>() }

    val productosFiltrados = listaSombreros
        .filter { categoriaSeleccionada == "Todos" || it.categoria == categoriaSeleccionada }
        .filter {
            it.name.contains(busqueda, ignoreCase = true) ||
                    it.description.contains(busqueda, ignoreCase = true)
        }
        .let { lista ->
            when (orden) {
                Orden.PRECIO_MENOR -> lista.sortedBy { it.precio }
                Orden.PRECIO_MAYOR -> lista.sortedByDescending { it.precio }
                Orden.CALIFICACION -> lista.sortedByDescending { it.calificacion }
                Orden.NINGUNO -> lista
            }
        }

    val totalItems = carrito.sumOf { it.cantidad }

    fun irA(ruta: String) {
        navController.navigate(ruta) {
            popUpTo(RUTA_CLIMA)
            launchSingleTop = true
        }
    }

    fun agregarAlCarrito(producto: Sombrero, cantidad: Int) {
        val indice = carrito.indexOfFirst { it.producto.id == producto.id }
        if (indice >= 0) {
            val actual = carrito[indice]
            carrito[indice] = actual.copy(cantidad = actual.cantidad + cantidad)
        } else {
            carrito.add(ItemCarrito(producto, cantidad))
        }
    }

    fun cambiarCantidad(producto: Sombrero, cambio: Int) {
        val indice = carrito.indexOfFirst { it.producto.id == producto.id }
        if (indice >= 0) {
            val nueva = carrito[indice].cantidad + cambio
            if (nueva <= 0) {
                carrito.removeAt(indice)
            } else {
                carrito[indice] = carrito[indice].copy(cantidad = nueva)
            }
        }
    }

    fun finalizarCompra() {
        val itemsCompra = carrito.toList()
        val clienteLimpio = nombreCliente.trim()
        val cedulaLimpia = cedulaCliente.trim().ifBlank { "N/A" }
        val direccionLimpia = direccionCliente.trim().ifBlank { "Entrega en taller" }
        val ciudadLimpia = ciudadCliente.trim().ifBlank { "Pereira" }
        val totalCompra = itemsCompra.sumOf { it.producto.precio * it.cantidad }
        val cantidadTotal = itemsCompra.sumOf { it.cantidad }
        val detalleTexto = itemsCompra.joinToString(", ") { "${it.cantidad}x ${it.producto.name}" }

        // 1. Generar factura para mostrar en pantalla y compartir
        val factura = Factura(
            numero = pedidosRemotos.size + 1,
            fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date()),
            cliente = clienteLimpio,
            celular = celularCliente,
            items = itemsCompra,
            total = totalCompra
        )
        facturas.add(0, factura)

        // 2. Guardar el pedido en el servidor (MockAPI)
        val nuevoPedido = Pedido(
            clienteNombre = clienteLimpio,
            clienteDireccion = direccionLimpia,
            clienteCiudad = ciudadLimpia,
            clienteCedula = cedulaLimpia,
            clienteCelular = celularCliente,
            detalleSombreros = detalleTexto,
            cantidad = cantidadTotal,
            total = totalCompra,
            estado = "PENDIENTE",
            fecha = fechaHoy()
        )
        pedidoViewModel.crearPedido(nuevoPedido)

        carrito.clear()
        nombreCliente = ""
        cedulaCliente = ""
        celularCliente = ""
        direccionCliente = ""
        ciudadCliente = ""

        navController.navigate(Rutas.factura(factura.numero)) {
            popUpTo(Rutas.CARRITO) { inclusive = true }
        }
    }

    val seccion = when (rutaActual) {
        RUTA_CLIMA -> RUTA_CLIMA
        RUTA_FINANZAS -> RUTA_FINANZAS
        Rutas.TRABAJO -> Rutas.TRABAJO
        else -> Rutas.PEDIDOS
    }

    val titulo = when (rutaActual) {
        RUTA_CLIMA -> "🌤️ Clima"
        RUTA_FINANZAS -> "💰 Finanzas"
        Rutas.TRABAJO -> "💻 Trabajo"
        Rutas.INICIO -> "🎩 Catálogo de sombreros"
        Rutas.CANTIDAD -> "Elegir cantidad"
        Rutas.CARRITO -> "🛒 Resumen del pedido"
        Rutas.FACTURA -> "Factura del pedido"
        else -> "📋 Pedidos"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titulo) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    TextButton(onClick = onCerrarSesion) {
                        Text("Salir", color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = seccion == RUTA_CLIMA,
                    onClick = { irA(RUTA_CLIMA) },
                    icon = { Text("🌤️") },
                    label = { Text("Clima") }
                )
                NavigationBarItem(
                    selected = seccion == RUTA_FINANZAS,
                    onClick = { irA(RUTA_FINANZAS) },
                    icon = { Text("💰") },
                    label = { Text("Finanzas") }
                )
                NavigationBarItem(
                    selected = seccion == Rutas.TRABAJO,
                    onClick = { irA(Rutas.TRABAJO) },
                    icon = { Text("💻") },
                    label = { Text("Trabajo") }
                )
                NavigationBarItem(
                    selected = seccion == Rutas.PEDIDOS,
                    onClick = { irA(Rutas.PEDIDOS) },
                    icon = { Text("📋") },
                    label = { Text("Pedidos") }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = RUTA_CLIMA,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(RUTA_CLIMA) {
                DashboardScreen(
                    modifier = Modifier.fillMaxSize(),
                    clima = climaActual,
                    cargando = climaCargando,
                    error = errorClima,
                    onReintentar = { climaViewModel.cargarClima() },
                    onProbarAlertaLluvia = {
                        val temp = climaActual?.temperatura ?: 19.0
                        val mm = if ((climaActual?.lluvia ?: 0.0) > 0.0) climaActual!!.lluvia else 2.5
                        dispararAlertaLluvia(temp, mm)
                    }
                )
            }

            composable(RUTA_FINANZAS) {
                FinanzasScreen(
                    modifier = Modifier.fillMaxSize(),
                    ingresos = ingresos,
                    gastos = gastos,
                    reportes = reportesPago,
                    trabajadores = trabajadores,
                    prestamos = prestamos,
                    saldosPrestamos = saldosPrestamos,
                    onAgregarGasto = { concepto, monto, fotoPath ->
                        trabajoViewModel.agregarGasto(concepto, monto, fotoPath)
                    },
                    onEliminarGasto = { trabajoViewModel.eliminarGasto(it) },
                    onLiquidarNomina = { trabajadorId, metodo, firmaPath ->
                        trabajoViewModel.liquidarNomina(trabajadorId, metodo, firmaPath)
                    },
                    onAgregarPrestamo = { trabajadorId, tipo, monto, motivo ->
                        trabajoViewModel.agregarPrestamo(trabajadorId, tipo, monto, motivo)
                    },
                    onAlternarPrestamoSaldado = { trabajoViewModel.alternarPrestamoSaldado(it) },
                    onEliminarPrestamo = { trabajoViewModel.eliminarPrestamo(it) }
                )
            }

            composable(Rutas.TRABAJO) {
                TrabajoScreen(
                    modifier = Modifier.fillMaxSize(),
                    viewModel = trabajoViewModel
                )
            }

            composable(Rutas.PEDIDOS) {
                PedidosApiScreen(
                    modifier = Modifier.fillMaxSize(),
                    pedidos = pedidosRemotos,
                    cargando = pedidosCargando,
                    operando = pedidosOperando,
                    error = pedidosError,
                    onRecargar = { pedidoViewModel.cargarPedidos() },
                    onIrAElegirSombreros = { nombre, cedula, celular, direccion, ciudad ->
                        carrito.clear()
                        nombreCliente = nombre
                        cedulaCliente = cedula
                        celularCliente = celular
                        direccionCliente = direccion
                        ciudadCliente = ciudad
                        navController.navigate(Rutas.INICIO)
                    },
                    onActualizarPedido = { pedidoViewModel.actualizarPedido(it) },
                    onEliminarPedido = { pedidoViewModel.eliminarPedido(it) },
                    onMarcarEnviado = { pedido, fotoPath ->
                        pedidoViewModel.marcarEnviado(pedido, fotoPath)
                    }
                )
            }

            composable(Rutas.INICIO) {
                CatalogoScreen(
                    modifier = Modifier.fillMaxSize(),
                    productos = productosFiltrados,
                    categoriaSeleccionada = categoriaSeleccionada,
                    onCategoria = { categoriaSeleccionada = it },
                    orden = orden,
                    onOrden = { orden = it },
                    busqueda = busqueda,
                    onBusquedaChange = { busqueda = it },
                    itemsEnCarrito = totalItems,
                    onVerCarrito = { navController.navigate(Rutas.CARRITO) },
                    onComprar = { navController.navigate(Rutas.cantidad(it.id)) }
                )
            }

            composable(
                route = Rutas.CANTIDAD,
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { entrada ->
                val id = entrada.arguments?.getInt("id")
                val producto = listaSombreros.firstOrNull { it.id == id }
                if (producto != null) {
                    CantidadScreen(
                        modifier = Modifier.fillMaxSize(),
                        producto = producto,
                        onAgregarYSeguir = { cantidad ->
                            agregarAlCarrito(producto, cantidad)
                            navController.popBackStack()
                        },
                        onAgregarYFinalizar = { cantidad ->
                            agregarAlCarrito(producto, cantidad)
                            navController.navigate(Rutas.CARRITO) {
                                popUpTo(Rutas.CANTIDAD) { inclusive = true }
                            }
                        }
                    )
                }
            }

            composable(Rutas.CARRITO) {
                CheckoutScreen(
                    modifier = Modifier.fillMaxSize(),
                    carrito = carrito,
                    nombre = nombreCliente,
                    onNombreChange = { nombreCliente = it },
                    celular = celularCliente,
                    onCelularChange = { celularCliente = it.filter { c -> c.isDigit() } },
                    onCambiarCantidad = { producto, cambio -> cambiarCantidad(producto, cambio) },
                    onSeguirElegiendo = { navController.popBackStack() },
                    onFinalizar = { finalizarCompra() }
                )
            }

            composable(
                route = Rutas.FACTURA,
                arguments = listOf(navArgument("numero") { type = NavType.IntType })
            ) { entrada ->
                val numero = entrada.arguments?.getInt("numero")
                val factura = facturas.firstOrNull { it.numero == numero }
                if (factura != null) {
                    FacturaScreen(
                        modifier = Modifier.fillMaxSize(),
                        factura = factura,
                        onVerPedidos = { irA(Rutas.PEDIDOS) },
                        onVolverInicio = { irA(Rutas.PEDIDOS) }
                    )
                }
            }
        }
    }
}