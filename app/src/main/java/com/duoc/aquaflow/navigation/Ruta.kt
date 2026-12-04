package com.duoc.aquaflow.navigation

import com.duoc.aquaflow.BuildConfig
import com.duoc.aquaflow.data.HistorialDemo

import android.net.Uri
import android.content.Context
import com.duoc.aquaflow.model.Rol
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.duoc.aquaflow.data.local.AquaFlowDatabase
import com.duoc.aquaflow.data.remote.FaenasRemotas
import com.duoc.aquaflow.data.remote.SincronizacionFaenas
import com.duoc.aquaflow.data.local.EstadoEnvio
import kotlinx.coroutines.flow.flowOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.duoc.aquaflow.data.repository.PreChequeoRepository
import com.duoc.aquaflow.model.ResumenFaena
import com.duoc.aquaflow.model.FamiliaTablas
import com.duoc.aquaflow.model.InmersionAnterior
import com.duoc.aquaflow.model.PreChequeo
import com.duoc.aquaflow.model.Usuario
import com.duoc.aquaflow.model.CENTROS_MARITIMOS
import com.duoc.aquaflow.ui.navigation.Tab
import com.duoc.aquaflow.ui.components.deseleccionarAlTocarODeslizar
import com.duoc.aquaflow.ui.components.ConsultaDescompresionDialog
import com.duoc.aquaflow.ui.navigation.tabsPara
import com.duoc.aquaflow.ui.screens.AperturaFaenaScreen
import com.duoc.aquaflow.ui.screens.AstScreen
import com.duoc.aquaflow.ui.screens.BorradoresScreen
import com.duoc.aquaflow.ui.screens.ChecklistScreen
import com.duoc.aquaflow.ui.screens.DashboardScreen
import com.duoc.aquaflow.ui.screens.EncuestaSaludScreen
import com.duoc.aquaflow.ui.screens.LoginScreen
import com.duoc.aquaflow.ui.screens.ResumenFaenaScreen
import com.duoc.aquaflow.ui.screens.EditorResumenFaena
import com.duoc.aquaflow.ui.screens.SeccionResumen
import com.duoc.aquaflow.ui.screens.TareasScreen
import com.duoc.aquaflow.ui.screens.historial.DetalleAperturaScreen
import com.duoc.aquaflow.ui.screens.historial.AperturasRecibidasScreen
import com.duoc.aquaflow.ui.screens.historial.DetalleFaenaScreen
import com.duoc.aquaflow.ui.screens.historial.HistorialScreen
import com.duoc.aquaflow.viewmodel.AstViewModel
import com.duoc.aquaflow.viewmodel.AperturasRecibidasViewModel
import com.duoc.aquaflow.viewmodel.DashboardViewModel
import com.duoc.aquaflow.viewmodel.DetalleAperturaViewModel
import com.duoc.aquaflow.viewmodel.EncuestaSaludViewModel
import com.duoc.aquaflow.viewmodel.FaenaViewModel
import com.duoc.aquaflow.viewmodel.HistorialViewModel
import com.duoc.aquaflow.viewmodel.ResumenFaenaViewModel
import com.duoc.aquaflow.viewmodel.MeteorologiaViewModel
import com.duoc.aquaflow.viewmodel.ChecklistViewModel
import com.duoc.aquaflow.viewmodel.TareasViewModel
import com.duoc.aquaflow.viewmodel.PronosticoUbicacionViewModel
import com.duoc.aquaflow.data.remote.MeteorologiaApi
import com.duoc.aquaflow.data.remote.PronosticoApi
import com.duoc.aquaflow.data.repository.MeteorologiaRepository
import com.duoc.aquaflow.data.repository.ResultadoMeteorologia
import com.duoc.aquaflow.viewmodel.SesionViewModel
import kotlinx.coroutines.CancellationException

private const val MODO_DEMO_SIN_PERSISTENCIA = false

object Ruta {
    const val LOGIN = "login"
    const val DASHBOARD = "dashboard"
    const val BORRADORES = "borradores"
    const val HISTORIAL = "historial"
    const val APERTURAS_RECIBIDAS = "aperturas-recibidas"
    const val CIERRES_RECIBIDOS = "cierres-recibidos"
    const val DETALLE_APERTURA = "historial/{aperturaId}"
    const val FAENA = "faena?aperturaId={aperturaId}"
    const val APERTURA = "faena/apertura"
    const val CHECKLIST = "faena/checklist"
    const val SALUD = "faena/salud"
    const val AST = "faena/ast"
    const val TAREAS = "faena/tareas"
    const val RESUMEN = "faena/resumen"
    const val EDITAR_RESUMEN = "faena/resumen/editar"
}

@Composable
fun AquaFlowNavHost(
    backendUrl: String = "",
    authUrl: String = "",
    modoOscuro: Boolean = false,
    onModoOscuro: ((Boolean) -> Unit)? = null
) {
    val nav = rememberNavController()
    val context = LocalContext.current.applicationContext
    val repository = remember(context) {
        PreChequeoRepository(AquaFlowDatabase.obtener(context).preChequeoDao())
    }
    val fabricaMeteorologia = remember(context) {
        viewModelFactory {
            initializer {
                val red = context.getSystemService(android.net.ConnectivityManager::class.java)
                MeteorologiaViewModel(MeteorologiaRepository(MeteorologiaApi.crear(), hayRed = {
                    red?.getNetworkCapabilities(red.activeNetwork)
                        ?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                }))
            }
        }
    }
    val sincronizacion = remember(context, backendUrl) {
        backendUrl.takeIf { it.isNotBlank() }?.let { SincronizacionFaenas(context, it) }
    }
    val sesionFactory = remember(backendUrl, authUrl, sincronizacion) {
        viewModelFactory {
            initializer {
                SesionViewModel(
                    remoto = backendUrl.takeIf { it.isNotBlank() }?.let(::FaenasRemotas),
                    sincronizacion = sincronizacion,
                    autenticacionRemota = authUrl.takeIf { it.isNotBlank() }?.let(::FaenasRemotas)
                )
            }
        }
    }
    val sesion: SesionViewModel = viewModel(factory = sesionFactory)
    val servidor = sesion.remoto
    val faenaFactory = remember(repository, servidor) {
        viewModelFactory {
            initializer {
                FaenaViewModel(
                    borradores = repository,
                    registro = repository,
                    persistenciaHabilitada = !MODO_DEMO_SIN_PERSISTENCIA,
                    consultaAperturas = repository
                )
            }
        }
    }
    val usuario by sesion.usuario.collectAsState()
    val supervisor = usuario?.takeIf { it.rol == Rol.SUPERVISOR }?.nombre
    val envios by remember(sincronizacion, supervisor) {
        if (supervisor == null || sincronizacion == null) flowOf(emptyList())
        else sincronizacion.observar(supervisor)
    }.collectAsState(initial = emptyList())
    val alcance = rememberCoroutineScope()

    // Si Android restaura las rutas sin una sesión, volvemos al ingreso.
    LaunchedEffect(usuario) {
        if (usuario == null && nav.currentDestination?.route != Ruta.LOGIN) {
            nav.navigate(Ruta.LOGIN) {
                popUpTo(nav.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    fun irATab(tab: Tab) {
        nav.navigate(tab.ruta) {
            popUpTo(Ruta.DASHBOARD) { inclusive = false }
            launchSingleTop = true
        }
    }

    val entradaActual by nav.currentBackStackEntryAsState()
    val modifierNav = if (entradaActual?.destination?.route?.let { it != Ruta.LOGIN } == true) {
        Modifier.deseleccionarAlTocarODeslizar()
    } else {
        Modifier
    }
    NavHost(navController = nav, startDestination = Ruta.LOGIN, modifier = modifierNav) {
        composable(Ruta.LOGIN) {
            LoginScreen(
                sesion = sesion,
                onIngresoExitoso = {
                    nav.navigate(Ruta.DASHBOARD) {
                        popUpTo(Ruta.LOGIN) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Ruta.DASHBOARD) {
            usuario?.let { actual ->
                val factory = remember(repository, actual) {
                    viewModelFactory { initializer { DashboardViewModel(repository, actual) } }
                }
                val vm: DashboardViewModel = viewModel(factory = factory)
                val state by vm.state.collectAsState()
                val fabricaPronostico = remember(context) {
                    viewModelFactory { initializer { PronosticoUbicacionViewModel(context, PronosticoApi.crear()) } }
                }
                val pronostico: PronosticoUbicacionViewModel = viewModel(factory = fabricaPronostico)

                DashboardScreen(
                    usuario = actual,
                    modoOscuro = modoOscuro,
                    onModoOscuro = onModoOscuro,
                    pronostico = pronostico,
                    tabs = tabsPara(actual.rol),
                    faenas = state.faenas,
                    faenaDemostracion = HistorialDemo.faenaInicio.takeIf { BuildConfig.DEBUG },
                    cargando = state.cargando,
                    error = state.error,
                    onReintentar = vm::reintentar,
                    onVerFaena = { id -> nav.navigate("historial/${Uri.encode(id)}") },
                    onNuevaFaena = { if (actual.rol == Rol.SUPERVISOR) nav.navigate("faena") },
                    onAbrirBorradores = { if (actual.rol == Rol.SUPERVISOR) nav.navigate(Ruta.BORRADORES) },
                    onAperturasRecibidas = servidor?.let { { nav.navigate(Ruta.APERTURAS_RECIBIDAS) } },
                    envios = envios,
                    onReintentarEnvio = { id -> alcance.launch { sincronizacion?.reintentar(actual.nombre, id) } },
                    onTab = ::irATab,
                    onSalir = {
                        sesion.salir()
                        nav.navigate(Ruta.LOGIN) {
                            popUpTo(nav.graph.id) { inclusive = true }
                        }
                    }
                )
            }
        }

        listOf(Ruta.APERTURAS_RECIBIDAS, Ruta.CIERRES_RECIBIDOS).forEach { ruta ->
            composable(ruta) {
                if (usuario != null && servidor != null) {
                    val factory = remember(servidor) {
                        viewModelFactory { initializer { AperturasRecibidasViewModel(servidor) } }
                    }
                    val vm: AperturasRecibidasViewModel = viewModel(factory = factory)
                    val state by vm.state.collectAsState()
                    AperturasRecibidasScreen(
                        state, vm::actualizar,
                        soloCierres = ruta == Ruta.CIERRES_RECIBIDOS,
                        propias = usuario?.rol == Rol.SUPERVISOR,
                        onVolver = { nav.popBackStack() },
                        onDetalle = { nav.navigate("historial/${Uri.encode(it)}") }
                    )
                }
            }
        }

        composable(Ruta.BORRADORES) {
            usuario?.takeIf { it.rol == Rol.SUPERVISOR }?.let { actual ->
                val factory = remember(repository, actual) {
                    viewModelFactory { initializer { DashboardViewModel(repository, actual) } }
                }
                val vm: DashboardViewModel = viewModel(factory = factory)
                val state by vm.state.collectAsState()

                BorradoresScreen(
                    faenas = state.faenas,
                    cargando = state.cargando,
                    error = state.error,
                    onReintentar = vm::reintentar,
                    onEditarBorrador = { id ->
                        if (servidor == null) nav.navigate("faena?aperturaId=${Uri.encode(id)}")
                        else nav.navigate("historial/${Uri.encode(id)}")
                    },
                    onEliminarBorrador = { repository.eliminarBorrador(it, actual) },
                    onVolver = { nav.popBackStack() }
                )
            }
        }

        composable(Ruta.HISTORIAL) {
            usuario?.let { actual ->
                val factory = remember(repository, actual) {
                    viewModelFactory { initializer { HistorialViewModel(repository, actual) } }
                }
                val vm: HistorialViewModel = viewModel(factory = factory)
                val state by vm.state.collectAsState()
                HistorialScreen(
                    state = state, tabs = tabsPara(actual.rol), onTab = ::irATab,
                    rol = actual.rol,
                    onTexto = vm::onTexto, onCategoria = vm::onCategoria, onFecha = vm::onFecha,
                    onLimpiar = vm::limpiar, onReintentar = vm::reintentar,
                    onDetalle = { nav.navigate("historial/${Uri.encode(it)}") },
                    onCierresRecibidos = if (actual.rol == Rol.JEFE && servidor != null) {
                        { nav.navigate(Ruta.CIERRES_RECIBIDOS) }
                    } else null
                )
            }
        }

        composable(Ruta.DETALLE_APERTURA,
            arguments = listOf(navArgument("aperturaId") { type = NavType.StringType })
        ) { entrada ->
            usuario?.let { actual ->
                val id = requireNotNull(entrada.arguments?.getString("aperturaId"))
                val factory = remember(repository, actual, id, servidor) {
                    viewModelFactory {
                        initializer { DetalleAperturaViewModel(repository, actual, id, repository, repository, servidor, context) }
                    }
                }
                val vm: DetalleAperturaViewModel = viewModel(factory = factory)
                val state by vm.state.collectAsState()
                val preferenciasTablas = remember(context) {
                    context.getSharedPreferences("plan_inmersion", Context.MODE_PRIVATE)
                }
                var familiaTablas by remember(preferenciasTablas, actual.nombre) {
                    val nombre = preferenciasTablas.getString(actual.nombre, null)
                    mutableStateOf(FamiliaTablas.entries.find { it.name == nombre })
                }
                val faenaGuardada = state.faena
                val envio = envios.firstOrNull { it.faena == id }
                LaunchedEffect(envio?.estado) {
                    if (envio?.estado == EstadoEnvio.SINCRONIZADO.name) vm.reintentar()
                }
                if (faenaGuardada != null) {
                    val apertura = faenaGuardada.resumen.apertura
                    val centro = CENTROS_MARITIMOS.firstOrNull { it.id == apertura.centroId }
                        ?: CENTROS_MARITIMOS.firstOrNull { it.nombre == apertura.centroCultivo }
                    val climaVm: MeteorologiaViewModel = viewModel(key = "clima-detalle-$id", factory = fabricaMeteorologia)
                    val climaDetalle by climaVm.ui.collectAsState()
                    DetalleFaenaScreen(
                        vm = viewModel(),
                        faena = faenaGuardada,
                        rol = actual.rol,
                        nombreUsuario = actual.nombre,
                        onDecidir = vm::decidir,
                        onAuditarAutorizacion = vm::auditarAutorizacion,
                        onVolver = { nav.popBackStack() },
                        onFinalizar = { nav.popBackStack() },
                        climaActual = climaDetalle,
                        onConsultarClima = centro?.let { ubicacion ->
                            {
                                if (climaDetalle.centro == ubicacion) climaVm.actualizar()
                                else climaVm.seleccionar(ubicacion.id)
                            }
                        },
                        onCerrar = vm::cerrar,
                        cierrePublicado = state.cierrePublicado,
                        onIniciar = vm::iniciar,
                        ocupado = state.guardando,
                        errorExterno = state.errorDecision ?: state.error,
                        envio = envio,
                        expedienteRemoto = state.expedienteRemoto,
                        onActualizar = servidor?.let { vm::reintentar },
                        onRetirar = if (actual.rol == Rol.SUPERVISOR) servidor?.let { vm::retirar } else null,
                        onEditarExpediente = if (actual.rol == Rol.SUPERVISOR && servidor != null) {
                            if (envio?.estado == EstadoEnvio.PENDIENTE.name) null
                            else { { vm.prepararEdicion(repository, envio?.estado == EstadoEnvio.SINCRONIZADO.name) {
                                nav.navigate("faena?aperturaId=${Uri.encode(id)}")
                            } } }
                        } else null,
                        onRevisarAlerta = if (actual.rol == Rol.JEFE) servidor?.let { vm::revisarAlerta } else null,
                        familiaTablas = familiaTablas,
                        consultaDescompresion = { cerrar ->
                            ConsultaDescompresion(
                                apertura, actual, repository, servidor, familiaTablas,
                                onCambiarFamilia = { seleccion ->
                                    familiaTablas = seleccion
                                    preferenciasTablas.edit().putString(actual.nombre, seleccion.name).apply()
                                },
                                onCerrar = cerrar
                            )
                        }
                    )
                } else {
                    DetalleAperturaScreen(state, onVolver = { nav.popBackStack() }, onReintentar = vm::reintentar)
                }
            }
        }

        navigation(
            startDestination = Ruta.APERTURA,
            route = Ruta.FAENA,
            arguments = listOf(navArgument("aperturaId") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) {
            composable(Ruta.APERTURA) { entrada ->
                val graphEntry = remember(entrada) { nav.getBackStackEntry(Ruta.FAENA) }
                val aperturaId = graphEntry.arguments?.getString("aperturaId")
                val faena: FaenaViewModel = viewModel(viewModelStoreOwner = graphEntry, factory = faenaFactory)
                val ui by faena.ui.collectAsState()
                val actual = usuario

                LaunchedEffect(actual, aperturaId) {
                    actual?.let {
                        if (aperturaId != null) faena.iniciar(it, aperturaId)
                        else {
                            faena.iniciar(it)
                        }
                    }
                }

                val clima: MeteorologiaViewModel = viewModel(viewModelStoreOwner = graphEntry, factory = fabricaMeteorologia)
                val meteorologia by clima.ui.collectAsState()
                LaunchedEffect(ui.apertura.centroId) { clima.seleccionar(ui.apertura.centroId) }
                LaunchedEffect(ui.apertura.id, meteorologia) {
                    val condiciones = (meteorologia.resultado as? ResultadoMeteorologia.Disponible)?.condiciones
                    val centro = meteorologia.centro
                    if (condiciones != null && centro != null) {
                        faena.registrarMeteorologia(ui.apertura.id, centro.id, condiciones)
                    }
                }
                AperturaFaenaScreen(
                    ui = ui,
                    meteorologia = meteorologia,
                    onActualizarMeteorologia = clima::actualizar,
                    onEditarImc = faena::editarImc,
                    onCambiar = faena::actualizar,
                    onGuardar = {
                        faena.guardarApertura {
                            nav.popBackStack(Ruta.DASHBOARD, inclusive = false)
                        }
                    },
                    onRecuperar = faena::recuperarApertura,
                    onContinuar = {
                        faena.guardarApertura(continuar = true) {
                            nav.navigate(Ruta.CHECKLIST)
                        }
                    },
                    onSalir = {
                        nav.popBackStack(Ruta.DASHBOARD, inclusive = false)
                    }
                )
            }

            composable(Ruta.CHECKLIST) { entrada ->
                val graphEntry = remember(entrada) { nav.getBackStackEntry(Ruta.FAENA) }
                val faena: FaenaViewModel = viewModel(viewModelStoreOwner = graphEntry, factory = faenaFactory)
                val ui by faena.ui.collectAsState()
                if (ui.apertura.id.isBlank()) return@composable
                val checklistVm: ChecklistViewModel = viewModel(
                    viewModelStoreOwner = graphEntry, key = "checklist-${ui.apertura.id}-${ui.revisionFormularios}"
                )
                ChecklistScreen(
                    ocupado = ui.ocupado, errorExterno = ui.error,
                    faenaId = ui.apertura.id,
                    checklistInicial = ui.checklist,
                    vm = checklistVm,
                    centroCultivo = ui.apertura.centroCultivo,
                    supervisor = ui.apertura.supervisorACargo,
                    buzoTitular = ui.apertura.buzoAsignado,
                    buzoReserva = ui.apertura.buzoEmergencia,
                    mensaje = ui.mensaje,
                    onBloqueo = { faena.registrarBloqueo("Continuar desde checklist", it) },
                    onGuardar = { checklist ->
                        faena.registrarChecklist(checklist) { nav.navigate(Ruta.SALUD) }
                    },
                    onGuardarBorrador = { checklist ->
                        faena.guardarBorradorChecklist(checklist) {
                            nav.popBackStack(Ruta.DASHBOARD, inclusive = false)
                        }
                    },
                    onVolver = { nav.popBackStack() }
                )
            }

            composable(Ruta.SALUD) { entrada ->
                val graphEntry = remember(entrada) { nav.getBackStackEntry(Ruta.FAENA) }
                val faena: FaenaViewModel = viewModel(viewModelStoreOwner = graphEntry, factory = faenaFactory)
                val ui by faena.ui.collectAsState()
                if (ui.apertura.id.isBlank()) return@composable
                val saludVm: EncuestaSaludViewModel = viewModel(
                    viewModelStoreOwner = graphEntry, key = "salud-${ui.apertura.id}-${ui.revisionFormularios}"
                )
                LaunchedEffect(saludVm, ui.encuesta) {
                    ui.encuesta?.let(saludVm::cargar)
                }
                val reserva = ui.apertura.buzoEmergencia
                val saludReservaVm: EncuestaSaludViewModel? = if (reserva != null) viewModel(
                    viewModelStoreOwner = graphEntry,
                    key = "salud-reserva-${ui.apertura.id}-${ui.revisionFormularios}-${reserva.id}"
                ) else null
                LaunchedEffect(saludReservaVm, ui.encuesta) {
                    ui.encuesta?.delBuzoReserva(reserva?.id)?.let { saludReservaVm?.cargar(it) }
                }

                EncuestaSaludScreen(
                    vm = saludVm,
                    vmReserva = saludReservaVm,
                    buzoReserva = reserva,
                    ocupado = ui.ocupado, errorExterno = ui.error,
                    buzo = ui.apertura.buzoAsignado.ifBlank { "Buzo por asignar" },
                    centroCultivo = ui.apertura.centroCultivo,
                    onGuardar = { encuesta ->
                        faena.registrarEncuesta(encuesta) { nav.navigate(Ruta.AST) }
                    },
                    onGuardarBorrador = { encuesta ->
                        faena.guardarBorradorEncuesta(encuesta) {
                            nav.popBackStack(Ruta.DASHBOARD, inclusive = false)
                        }
                    },
                    onVolver = { nav.popBackStack() }
                )
            }

            composable(Ruta.AST) { entrada ->
                val graphEntry = remember(entrada) { nav.getBackStackEntry(Ruta.FAENA) }
                val faena: FaenaViewModel = viewModel(viewModelStoreOwner = graphEntry, factory = faenaFactory)
                val ui by faena.ui.collectAsState()

                if (ui.apertura.id.isBlank()) return@composable
                val astVm: AstViewModel = viewModel(
                    viewModelStoreOwner = graphEntry, key = "ast-${ui.apertura.id}-${ui.revisionFormularios}"
                )
                LaunchedEffect(astVm, ui.ast) { ui.ast?.let(astVm::cargar) }
                AstScreen(
                    vm = astVm,
                    ocupado = ui.ocupado, errorExterno = ui.error,
                    mensaje = ui.mensaje,
                    onBloqueo = { faena.registrarBloqueo("Continuar desde AST", it) },
                    centro = ui.apertura.centroCultivo.ifBlank { "Centro por definir" },
                    fecha = ui.apertura.fecha.ifBlank { "Sin fecha" },
                    onGuardar = { ast ->
                        faena.registrarAst(ast) { nav.navigate(Ruta.TAREAS) }
                    },
                    onGuardarBorrador = { ast ->
                        faena.guardarBorradorAst(ast) {
                            nav.popBackStack(Ruta.DASHBOARD, inclusive = false)
                        }
                    },
                    onVolver = { nav.popBackStack() }
                )
            }

            composable(Ruta.TAREAS) { entrada ->
                val graphEntry = remember(entrada) { nav.getBackStackEntry(Ruta.FAENA) }
                val faena: FaenaViewModel = viewModel(viewModelStoreOwner = graphEntry, factory = faenaFactory)
                val ui by faena.ui.collectAsState()
                if (ui.apertura.id.isBlank()) return@composable
                val tareasVm: TareasViewModel = viewModel(
                    viewModelStoreOwner = graphEntry, key = "tareas-${ui.apertura.id}-${ui.revisionFormularios}"
                )
                TareasScreen(
                    id = ui.apertura.id,
                    inicial = ui.tareas,
                    vm = tareasVm,
                    ocupado = ui.ocupado,
                    errorExterno = ui.error,
                    onGuardar = { tareas ->
                        faena.registrarTareas(tareas) { nav.navigate(Ruta.RESUMEN) }
                    },
                    onBorrador = { tareas ->
                        faena.guardarBorradorTareas(tareas) {
                            nav.popBackStack(Ruta.DASHBOARD, inclusive = false)
                        }
                    },
                    onVolver = { nav.popBackStack() }
                )
            }

            dialog(
                route = "${Ruta.EDITAR_RESUMEN}/{seccion}",
                arguments = listOf(navArgument("seccion") { type = NavType.StringType }),
                dialogProperties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    dismissOnClickOutside = false,
                    dismissOnBackPress = false
                )
            ) { entrada ->
                val graphEntry = remember(entrada) { nav.getBackStackEntry(Ruta.FAENA) }
                val faena: FaenaViewModel = viewModel(viewModelStoreOwner = graphEntry, factory = faenaFactory)
                val ui by faena.ui.collectAsState()
                val nombreSeccion = entrada.arguments?.getString("seccion")
                val seccion = SeccionResumen.entries.firstOrNull { it.name == nombreSeccion }
                if (seccion != null && usuario?.rol == Rol.SUPERVISOR && ui.decision == null && ui.apertura.id.isNotBlank()) {
                    EditorResumenFaena(seccion, faena) { nav.popBackStack() }
                } else {
                    LaunchedEffect(entrada) { nav.popBackStack() }
                }
            }

            composable(Ruta.RESUMEN) { entrada ->
                val graphEntry = remember(entrada) { nav.getBackStackEntry(Ruta.FAENA) }
                val faena: FaenaViewModel = viewModel(viewModelStoreOwner = graphEntry, factory = faenaFactory)
                val ui by faena.ui.collectAsState()
                val actual = usuario

                if (actual != null && ui.apertura.id.isNotBlank()) {
                    val resumen = ResumenFaena(ui.apertura, ui.checklist, ui.ast, ui.encuesta, ui.tareas)
                    val vm: ResumenFaenaViewModel = viewModel()
                    ResumenFaenaScreen(
                        vm = vm,
                        resumen = resumen,
                        decision = ui.decision,
                        rol = actual.rol,
                        nombreUsuario = actual.nombre,
                        modoDemo = MODO_DEMO_SIN_PERSISTENCIA,
                        ocupado = ui.ocupado,
                        onEditar = if (actual.rol == Rol.SUPERVISOR) {
                            { seccion -> nav.navigate("${Ruta.EDITAR_RESUMEN}/${seccion.name}") { launchSingleTop = true } }
                        } else null,
                        onDecidir = {},
                        onVolver = { nav.popBackStack() },
                        textoFinalizar = if (sincronizacion == null) "Ir al inicio" else "Guardar para sincronizar",
                        onFinalizar = {
                            val irAlInicio = {
                                nav.navigate(Ruta.DASHBOARD) {
                                    popUpTo(Ruta.DASHBOARD) { inclusive = true }
                                }
                            }
                            if (sincronizacion == null) irAlInicio()
                            else vm.enviar({ sincronizacion.encolar(actual.nombre, resumen) }, irAlInicio)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsultaDescompresion(
    apertura: PreChequeo,
    usuario: Usuario,
    repositorio: PreChequeoRepository,
    servidor: FaenasRemotas?,
    familia: FamiliaTablas?,
    onCambiarFamilia: (FamiliaTablas) -> Unit,
    onCerrar: () -> Unit
) {
    key(apertura.id, apertura.buzoId, usuario.nombre) {
        var recarga by remember { mutableIntStateOf(0) }
        var remota by remember { mutableStateOf<InmersionAnterior?>(null) }
        var consultando by remember { mutableStateOf(servidor != null) }
        var errorHistorial by remember { mutableStateOf(false) }
        val local by remember(repositorio) {
            repositorio.observarUltimaInmersion(apertura, usuario)
        }.collectAsState(initial = null)
        LaunchedEffect(servidor, recarga) {
            val servicio = servidor ?: return@LaunchedEffect
            consultando = true
            errorHistorial = false
            try {
                remota = servicio.ultimaInmersion(apertura)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                errorHistorial = true
            } finally {
                consultando = false
            }
        }
        val estadoHistorial = when {
            servidor == null -> "Historial de esta cuenta en el dispositivo."
            consultando -> "Consultando los registros de esta cuenta en el servidor…"
            errorHistorial -> "Servidor no disponible. Verifica si hay inmersiones en otras bitácoras."
            else -> "Historial disponible para esta cuenta. Verifica si hay registros externos."
        }
        ConsultaDescompresionDialog(
            familia = familia,
            buzo = apertura.buzoAsignado,
            anterior = listOfNotNull(local, remota).maxByOrNull { it.cierreRegistradoEn },
            estadoHistorial = estadoHistorial,
            consultando = consultando,
            onActualizarHistorial = servidor?.let { { recarga++ } },
            onCambiarFamilia = onCambiarFamilia,
            onCerrar = onCerrar
        )
    }
}
