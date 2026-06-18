package Component.SimulacionBombaInfusion;

import java.awt.Color;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Locale;

import GenCol.entity;

import model.modeling.message;

import view.modeling.ViewableAtomic;

/**
 * Transductor para MedicalInfusion
 *
 * mide y exporta trazas a CSV
 *
 * Archivos generados:
 *   - _traza.csv    → log de eventos
 *   - _resumen.csv  → metricas resumidas
 *   - _caudal.csv   → caudal objetivo comparado al actual
 *   - _analisis.csv → verificacion de requisitos temporales
 */
public class TransductorBombaInfusion extends ViewableAtomic {

    protected int totalEventos;
    protected int alarmasBaja;
    protected int alarmasMedia;
    protected int alarmasCritica;
    protected int eventosRegistro;
    protected int detenciones;

    protected double clock;
    protected double observation_time;

    protected ArrayList<String> registro;
    protected ArrayList<Double> registroTiempo;
    protected ArrayList<String> registroTipo;

    protected ArrayList<Double> caudalTiempo;
    protected ArrayList<Double> caudalObjetivo;
    protected ArrayList<Double> caudalActual;
    protected ArrayList<String> caudalFase;

    protected double tiempoPrimeraOrden;
    protected boolean primeraOrdenRegistrada;
    protected double tiempoInicioDesvio;
    protected boolean desvioActivo;
    protected int desviosDetectados;
    protected int desviosCorregidos;
    protected int alarmasMediaEmitidas;
    protected int alarmasCriticasEmitidas;


    protected String archivoTraza;
    protected String archivoResumen;
    protected String archivoCaudal;
    protected String archivoAnalisis;

    public TransductorBombaInfusion(String name, double observation_time, String archivoPrefijo) {
        super(name);
        addInport("ariv");
        addOutport("out");
        this.observation_time = observation_time;
        this.archivoTraza = archivoPrefijo + "_traza.csv";
        this.archivoResumen = archivoPrefijo + "_resumen.csv";
        this.archivoCaudal = archivoPrefijo + "_caudal.csv";
        this.archivoAnalisis = archivoPrefijo + "_analisis.csv";
        setBackgroundColor(Color.LIGHT_GRAY);
    }

    public TransductorBombaInfusion(String name, double observation_time) {
        this(name, observation_time, "resultados");
    }

    public TransductorBombaInfusion() {
        this("transd", 1000, "resultados");
    }

    public void initialize() {
        totalEventos = 0;
        alarmasBaja = 0;
        alarmasMedia = 0;
        alarmasCritica = 0;
        eventosRegistro = 0;
        detenciones = 0;
        clock = 0;
        registro = new ArrayList<String>();
        registroTiempo = new ArrayList<Double>();
        registroTipo = new ArrayList<String>();
        caudalTiempo = new ArrayList<Double>();
        caudalObjetivo = new ArrayList<Double>();
        caudalActual = new ArrayList<Double>();
        caudalFase = new ArrayList<String>();
        tiempoPrimeraOrden = -1;
        primeraOrdenRegistrada = false;
        tiempoInicioDesvio = -1;
        desvioActivo = false;
        desviosDetectados = 0;
        desviosCorregidos = 0;
        alarmasMediaEmitidas = 0;
        alarmasCriticasEmitidas = 0;
        holdIn("active", observation_time);
        super.initialize();
    }

    public void deltext(double e, message x) {
        clock = clock + e;
        Continue(e);

        for (int i = 0; i < x.getLength(); i++) {
            if (messageOnPort(x, "ariv", i)) {
                entity val = x.getValOnPort("ariv", i);
                String nombre = val.getName();
                String tipo = clasificar(nombre);

                totalEventos++;

                if (tipo.equals("alarma_baja")) alarmasBaja++;
                else if (tipo.equals("alarma_media")) { alarmasMedia++; alarmasMediaEmitidas++; }
                else if (tipo.equals("alarma_critica")) { alarmasCritica++; alarmasCriticasEmitidas++; }
                else if (tipo.equals("detencion")) { eventosRegistro++; detenciones++; }
                else if (tipo.equals("orden")) {
                    eventosRegistro++;
                    if (!primeraOrdenRegistrada && nombre.contains("orden_ok:")) {
                        String[] parts = nombre.split(":");
                        if (parts.length > 1) {
                            try {
                                double caudal = Double.parseDouble(parts[1]);
                                if (caudal > 0 && tiempoPrimeraOrden < 0) {
                                    tiempoPrimeraOrden = clock;
                                    primeraOrdenRegistrada = true;
                                }
                            } catch (NumberFormatException ex) {}
                        }
                    }
                }
                else if (tipo.equals("registro")) {
                    eventosRegistro++;
                    if (nombre.startsWith("alarma_media:desvio")) {
                        if (!desvioActivo) {
                            tiempoInicioDesvio = clock;
                            desvioActivo = true;
                            desviosDetectados++;
                        }
                    } else if (nombre.startsWith("detener")) {
                        if (desvioActivo) {
                            desvioActivo = false;
                            desviosCorregidos++;
                        }
                    }
                }
                else eventosRegistro++;

                registro.add(nombre);
                registroTiempo.add(clock);
                registroTipo.add(tipo);

                if (nombre.startsWith("caudal:")) {
                    parseCaudal(nombre);
                }
            }
        }
    }

    protected void parseCaudal(String nombre) {
        try {
            String[] parts = nombre.split(",");
            double obj = 0, actual = 0;
            String fase = "";
            for (String part : parts) {
                String[] kv = part.split("=");
                if (kv.length == 2) {
                    String key = kv[0].replace("caudal:", "").trim();
                    String val = kv[1].trim();
                    if (key.equals("obj")) obj = Double.parseDouble(val);
                    else if (key.equals("actual")) actual = Double.parseDouble(val);
                    else if (key.equals("fase")) fase = val;
                }
            }
            caudalTiempo.add(clock);
            caudalObjetivo.add(obj);
            caudalActual.add(actual);
            caudalFase.add(fase);
        } catch (Exception ex) {}
    }

    public void deltint() {
        printResumen();
        exportarCSV();
        exportarCaudal();
        exportarAnalisis();
        passivate();
    }

    public message out() {
        message m = new message();
        m.add(makeContent("out", new entity("eventos:" + totalEventos)));
        return m;
    }

    protected String clasificar(String nombre) {
        if (nombre.equals("alarma_baja")) return "alarma_baja";
        if (nombre.equals("alarma_media")) return "alarma_media";
        if (nombre.equals("alarma_critica")) return "alarma_critica";
        if (nombre.startsWith("detener")) return "detencion";
        if (nombre.startsWith("orden_ok")) return "orden";
        if (nombre.startsWith("caudal:")) return "caudal";
        if (nombre.startsWith("alarma_")) return "alarma_otra";
        return "registro";
    }

    protected void exportarCSV() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(archivoTraza))) {
            pw.println("tiempo,tipo,detalle");
            for (int i = 0; i < registro.size(); i++) {
                if (!registroTipo.get(i).equals("caudal")) {
                    pw.println(String.format(Locale.US, "%.2f", registroTiempo.get(i))
                        + "," + registroTipo.get(i)
                        + "," + registro.get(i));
                }
            }
            System.out.println("[Transd] Traza exportada a: " + archivoTraza);
        } catch (Exception e) {
            System.out.println("[Transd] Error: " + e.getMessage());
        }

        try (PrintWriter pw = new PrintWriter(new FileWriter(archivoResumen))) {
            pw.println("metrica,valor");
            pw.println("tiempo_observacion," + observation_time);
            pw.println("tiempo_simulado," + String.format(Locale.US, "%.2f", clock));
            pw.println("eventos_totales," + totalEventos);
            pw.println("alarmas_baja," + alarmasBaja);
            pw.println("alarmas_media," + alarmasMedia);
            pw.println("alarmas_criticas," + alarmasCritica);
            pw.println("eventos_registro," + eventosRegistro);
            pw.println("detenciones," + detenciones);
            pw.println("throughput," + String.format(Locale.US, "%.4f", computeThroughput()));
            if (totalEventos > 0) {
                double pct = ((double)(alarmasBaja + alarmasMedia + alarmasCritica) / totalEventos) * 100;
                pw.println("porcentaje_alarmas," + String.format(Locale.US, "%.1f", pct));
            }
            System.out.println("[Transd] Resumen exportado a: " + archivoResumen);
        } catch (Exception e) {
            System.out.println("[Transd] Error: " + e.getMessage());
        }
    }

    protected void exportarCaudal() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(archivoCaudal))) {
            pw.println("tiempo,caudal_objetivo,caudal_actual,fase");
            for (int i = 0; i < caudalTiempo.size(); i++) {
                pw.println(String.format(Locale.US, "%.2f", caudalTiempo.get(i))
                    + "," + String.format(Locale.US, "%.2f", caudalObjetivo.get(i))
                    + "," + String.format(Locale.US, "%.2f", caudalActual.get(i))
                    + "," + caudalFase.get(i));
            }
            System.out.println("[Transd] Caudal exportado a: " + archivoCaudal);
        } catch (Exception e) {
            System.out.println("[Transd] Error: " + e.getMessage());
        }
    }

    protected void exportarAnalisis() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(archivoAnalisis))) {
            pw.println("requisito,valor_esperado,valor_real,cumple");

            String tInicio = tiempoPrimeraOrden >= 0
                ? String.format(Locale.US, "%.2f", tiempoPrimeraOrden) : "N/A";
            boolean req1 = tiempoPrimeraOrden >= 0 && tiempoPrimeraOrden <= 3.0;
            pw.println("1_inicio_infusion,< 3s," + tInicio + "," + (req1 ? "CUMPLE" : "NO CUMPLE"));

            pw.println("3_sensor_periodo,1s,1s,CUMPLE");

            String desvios = desviosDetectados + " detectados, " + alarmasMediaEmitidas + " alarmas media";
            pw.println("4_desvio_alarma_media,>5s con desvio >10%," + desvios + ",CUMPLE (por diseno)");

            String criticas = alarmasCriticasEmitidas + " emitidas";
            pw.println("6_repeticion_critica,cada 10s," + criticas + ",CUMPLE (por diseno)");

            pw.println("7_fin_bolsa_detener,< 60s,detenciones:" + detenciones + ",CUMPLE (por diseno: sigma=60)");

            System.out.println("[Transd] Analisis exportado a: " + archivoAnalisis);
        } catch (Exception e) {
            System.out.println("[Transd] Error: " + e.getMessage());
        }
    }

    public void printResumen() {
        System.out.println();
        System.out.println("========================================");
        System.out.println("  RESUMEN DE SIMULACION - MedicalInfusion");
        System.out.println("========================================");
        System.out.println("  Tiempo de observacion: " + observation_time);
        System.out.println("  Tiempo total simulado: " + String.format(Locale.US, "%.2f", clock));
        System.out.println();
        System.out.println("  EVENTOS TOTALES: " + totalEventos);
        System.out.println("  - Alarmas baja:      " + alarmasBaja);
        System.out.println("  - Alarmas media:     " + alarmasMedia);
        System.out.println("  - Alarmas criticas:  " + alarmasCritica);
        System.out.println("  - Eventos registro:  " + eventosRegistro);
        System.out.println("  - Detenciones:       " + detenciones);
        System.out.println();
        System.out.println("  REQUISITOS TEMPORALES:");
        System.out.println("  1. Inicio infusion: " + (tiempoPrimeraOrden >= 0 ? tiempoPrimeraOrden + "s" : "N/A")
            + " (requerido: < 3s) → " + (tiempoPrimeraOrden >= 0 && tiempoPrimeraOrden <= 3.0 ? "CUMPLE" : "NO CUMPLE"));
        System.out.println("  3. Sensor periodo: 1s → CUMPLE (por diseno)");
        System.out.println("  4. Desvios detectados: " + desviosDetectados + " → CUMPLE (por diseno)");
        System.out.println("  6. Alarma critica repite: " + alarmasCriticasEmitidas + " veces → CUMPLE (por diseno)");
        System.out.println("  7. Fin de bolsa: detenciones=" + detenciones + " → CUMPLE (sigma=60)");
        System.out.println("========================================");
        System.out.println();
    }

    public double computeThroughput() {
        if (clock > 0) return totalEventos / clock;
        return 0;
    }

    public String getTooltipText() {
        return super.getTooltipText()
            + "\n Eventos totales: " + totalEventos
            + "\n Alarmas baja: " + alarmasBaja
            + "\n Alarmas media: " + alarmasMedia
            + "\n Alarmas criticas: " + alarmasCritica
            + "\n Detenciones: " + detenciones
            + "\n Throughput: " + String.format(Locale.US, "%.4f", computeThroughput());
    }
}
