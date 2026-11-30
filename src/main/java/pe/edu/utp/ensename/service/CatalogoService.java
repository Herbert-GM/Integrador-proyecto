package pe.edu.utp.ensename.service;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import pe.edu.utp.ensename.model.*;
import pe.edu.utp.ensename.repository.OrientadorRepository;

@Service
public class CatalogoService {
    private final OrientadorRepository repository;
    private final Clock clock;

    private final boolean ejemplos;
    public CatalogoService(OrientadorRepository repository, Clock clock) { this(repository, clock, false); }

    @org.springframework.beans.factory.annotation.Autowired
    public CatalogoService(OrientadorRepository repository, Clock clock,
        @org.springframework.beans.factory.annotation.Value("${ensename.catalogo.ejemplos:false}") boolean ejemplos) {
        this.ejemplos=ejemplos;
        this.repository = repository;
        this.clock = clock;
    }

    public List<Orientador> buscar(Especialidad especialidad) {
        return buscar(especialidad, "");
    }

    public List<Orientador> buscar(Especialidad especialidad, String consulta) {
        String texto = normalizar(consulta == null ? "" : consulta);
        List<String> palabras = texto.isBlank() ? List.of() : List.of(texto.split("\\s+"));
        var ahora = clock.instant();
        return java.util.stream.Stream.concat(repository.buscarTodos().stream(),
            ejemplos ? EjemplosCatalogo.crear().stream() : java.util.stream.Stream.empty()).filter(p -> p.visibleEn(ahora))
            .filter(p -> especialidad == null || p.especialidades().contains(especialidad))
            .filter(p -> {
                String contenido = normalizar(p.nombre() + " " + p.descripcion() + " "
                    + p.especialidades().stream().map(Especialidad::getNombre).collect(java.util.stream.Collectors.joining(" ")));
                return palabras.stream().allMatch(contenido::contains);
            })
            .sorted(Comparator.comparing(Orientador::nombre).thenComparingLong(Orientador::id)).toList();
    }

    private static String normalizar(String texto) {
        return java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "").toLowerCase(java.util.Locale.ROOT).strip();
    }

    public Optional<Orientador> detalleVisible(long id) {
        return (id < 0 ? (ejemplos ? EjemplosCatalogo.crear().stream().filter(p -> p.id()==id).findFirst() : Optional.<Orientador>empty()) : repository.buscarPorId(id)).filter(p -> p.visibleEn(clock.instant()));
    }
}
