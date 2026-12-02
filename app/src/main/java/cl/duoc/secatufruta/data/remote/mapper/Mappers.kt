package cl.duoc.secatufruta.data.remote.mapper

import cl.duoc.secatufruta.data.model.PedidoEntity
import cl.duoc.secatufruta.data.model.ProductoEntity
import cl.duoc.secatufruta.data.model.PuntoSucursal
import cl.duoc.secatufruta.data.model.UsuarioEntity
import cl.duoc.secatufruta.data.remote.dto.PedidoDto
import cl.duoc.secatufruta.data.remote.dto.ProductoDto
import cl.duoc.secatufruta.data.remote.dto.SucursalDto
import cl.duoc.secatufruta.data.remote.dto.UsuarioDto

// ── Usuario Mappers ──────────────────────────────────────────────────────────

fun UsuarioDto.toEntity(passwordTemporal: String = ""): UsuarioEntity = UsuarioEntity(
    correo = correo,
    nombre = nombre,
    password = passwordTemporal,
    telefono = telefono,
    direccion = direccion,
    rol = rol
)

fun UsuarioEntity.toDto(): UsuarioDto = UsuarioDto(
    correo = correo,
    nombre = nombre,
    telefono = telefono,
    direccion = direccion,
    rol = rol
)

// ── Producto Mappers ─────────────────────────────────────────────────────────

fun ProductoDto.toEntity(): ProductoEntity = ProductoEntity(
    id = id,
    nombre = nombre,
    categoria = categoria,
    precio = precio,
    stock = stock,
    formato = formato,
    codigoQr = codigoQr,
    imagenUri = imagenUri
)

fun ProductoEntity.toDto(): ProductoDto = ProductoDto(
    id = id,
    nombre = nombre,
    categoria = categoria,
    precio = precio,
    stock = stock,
    formato = formato,
    codigoQr = codigoQr,
    imagenUri = imagenUri
)

// ── Pedido Mappers ───────────────────────────────────────────────────────────

fun PedidoDto.toEntity(): PedidoEntity = PedidoEntity(
    id = id,
    clienteCorreo = clienteCorreo,
    fecha = fecha,
    detalle = detalle,
    total = total,
    estado = estado
)

fun PedidoEntity.toDto(): PedidoDto = PedidoDto(
    id = id,
    clienteCorreo = clienteCorreo,
    fecha = fecha,
    detalle = detalle,
    total = total,
    estado = estado
)

// ── Sucursal Mappers ─────────────────────────────────────────────────────────

fun SucursalDto.toModel(): PuntoSucursal = PuntoSucursal(
    id = id,
    nombre = nombre,
    tipo = tipo,
    direccion = direccion,
    horario = horario,
    latitud = latitud,
    longitud = longitud,
    indicaciones = indicaciones.ifBlank { "Presenta tu RUT o comprobante de compra para retirar tus productos." }
)

fun PuntoSucursal.toDto(): SucursalDto = SucursalDto(
    id = id,
    nombre = nombre,
    tipo = tipo,
    direccion = direccion,
    horario = horario,
    latitud = latitud,
    longitud = longitud,
    indicaciones = indicaciones
)
