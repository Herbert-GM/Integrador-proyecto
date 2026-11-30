package pe.edu.utp.ensename.service;

import java.util.List;
import java.util.Set;
import pe.edu.utp.ensename.model.*;
import static pe.edu.utp.ensename.model.Especialidad.*;

/** Contenido académico ficticio: no crea cuentas, teléfonos ni suscripciones. */
public final class EjemplosCatalogo {
    private EjemplosCatalogo() {}
    private static Orientador ejemplo(long id,String nombre,String descripcion,Especialidad... temas) {
        return new Orientador(-id,nombre+" · ejemplo",descripcion,Set.of(temas),null,true,true,null);
    }
    public static List<Orientador> crear() {
        return List.of(
            ejemplo(101,"Lucía","Practicamos inglés básico: vocabulario, tiempos verbales y comprensión de textos con ejercicios guiados.",INGLES),
            ejemplo(102,"Gabriel","Mejora tu conversación en inglés y prepara exposiciones con práctica de pronunciación y preguntas frecuentes.",INGLES,COMUNICACION),
            ejemplo(103,"Mariana","Comprende planificación, organización y gestión de equipos con casos de administración de empresas.",ADMINISTRACION),
            ejemplo(104,"Sebastián","Organiza un emprendimiento: modelo de negocio, objetivos y un plan de marketing inicial.",ADMINISTRACION,MARKETING),
            ejemplo(105,"Daniela","Practicamos asientos contables, balance general y estados financieros con casos sencillos.",CONTABILIDAD),
            ejemplo(106,"Rodrigo","Comprende oferta, demanda, costos y decisiones económicas mediante ejemplos cotidianos.",ECONOMIA),
            ejemplo(107,"Fernanda","Diseña estrategias de marketing digital: público objetivo, contenido y análisis de campañas.",MARKETING),
            ejemplo(108,"Nicolás","Interpreta tablas, probabilidades y medidas de tendencia central con ejercicios de estadística.",ESTADISTICA,MATEMATICAS),
            ejemplo(109,"Valentina","Mejora la redacción académica, la estructura de argumentos y tus exposiciones orales.",COMUNICACION),
            ejemplo(110,"Joaquín","Aprende Java: variables, estructuras de control, clases y objetos mediante ejercicios paso a paso.",PROGRAMACION),
            ejemplo(111,"Andrea","Diseña bases de datos y practica consultas SQL, relaciones y normalización con PostgreSQL.",BASES_DE_DATOS),
            ejemplo(112,"Diego","Resolvemos álgebra, funciones y cálculo explicando el razonamiento de cada paso.",MATEMATICAS)
        );
    }
}
