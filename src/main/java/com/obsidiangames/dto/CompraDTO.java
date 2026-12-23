package com.obsidiangames.dto;

import jakarta.validation.constraints.*;


public class CompraDTO {
    @NotBlank(message = "Escribe la dirección de entrega") @Size(min = 5, max = 180, message = "Usa entre 5 y 180 caracteres")
    private String direccion;

    @NotBlank(message = "Escribe la ciudad") @Size(min = 2, max = 80, message = "Usa entre 2 y 80 caracteres")
    private String ciudad;

    @NotBlank(message = "Selecciona una zona") @Pattern(regexp = "lima|provincia", message = "Selecciona una zona válida")
    private String zona = "lima";

    @NotBlank(message = "Selecciona un método de pago") @Pattern(regexp = "yape|debito|credito", message = "Selecciona un método de pago válido")
    private String metodoPago;

    @NotBlank @Pattern(regexp = "[a-f0-9-]{36}", message = "Vuelve a abrir la página de compra")
    private String token;

    @Size(max = 23, message = "Revisa el número de tarjeta")
    private String numeroTarjeta;

    @Size(max = 80, message = "El titular admite hasta 80 caracteres")
    private String titular;

    @Size(max = 5, message = "Usa el formato MM/AA")
    private String vencimiento;

    @Size(max = 4, message = "El código de seguridad tiene 3 o 4 dígitos")
    private String cvv;

    @Size(max = 8, message = "El DNI tiene 8 dígitos")
    private String documento;

    @Size(max = 9, message = "El celular tiene 9 dígitos")
    private String celularYape;

    @Size(max = 6, message = "El código tiene 6 dígitos")
    private String codigoYape;

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion == null ? null : direccion.trim(); }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad == null ? null : ciudad.trim(); }
    public String getZona() { return zona; }
    public void setZona(String zona) { this.zona = zona; }
    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getNumeroTarjeta() { return numeroTarjeta; }
    public void setNumeroTarjeta(String numeroTarjeta) { this.numeroTarjeta = numeroTarjeta; }
    public String getTitular() { return titular; }
    public void setTitular(String titular) { this.titular = titular; }
    public String getVencimiento() { return vencimiento; }
    public void setVencimiento(String vencimiento) { this.vencimiento = vencimiento; }
    public String getCvv() { return cvv; }
    public void setCvv(String cvv) { this.cvv = cvv; }
    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }
    public String getCelularYape() { return celularYape; }
    public void setCelularYape(String celularYape) { this.celularYape = celularYape; }
    public String getCodigoYape() { return codigoYape; }
    public void setCodigoYape(String codigoYape) { this.codigoYape = codigoYape; }

    public void limpiarDatosTemporales() { numeroTarjeta = null; cvv = null; codigoYape = null; }

}
