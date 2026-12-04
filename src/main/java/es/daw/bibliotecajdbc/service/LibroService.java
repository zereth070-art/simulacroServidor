package es.daw.bibliotecajdbc.service;

import es.daw.bibliotecajdbc.dto.FiltroLibrosDto;
import es.daw.bibliotecajdbc.exception.IsbnDuplicadoException;
import es.daw.bibliotecajdbc.exception.RecursoNoEncontradoException;
import es.daw.bibliotecajdbc.exception.SinEjemplaresException;
import es.daw.bibliotecajdbc.model.Autor;
import es.daw.bibliotecajdbc.model.Libro;
import es.daw.bibliotecajdbc.repository.AutorRepository;
import es.daw.bibliotecajdbc.repository.LibroRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class LibroService {

    private final LibroRepository libroRepository;
    private final AutorRepository autorRepository;



    /** Todos los filtros son opcionales. */
    /** Todos los filtros son opcionales: si llega null, ese filtro no se aplica. */
    public List<Libro> buscar(FiltroLibrosDto f) {
        //De aqui a hace 50 años en una variable para poder utilizarla
        LocalDate haceCincuenta = LocalDate.now().minusYears(50);

        Comparator<Libro> comparator = "titulo".equals(f.getOrden())
        ? Comparator.comparing(Libro::getTitulo, String.CASE_INSENSITIVE_ORDER)
        : Comparator.comparing(Libro::getFechaPublicacion).reversed();

        Stream<Libro> stream=  libroRepository.findAll().stream()
                .filter(l -> f.getAutorId()== null || l.getAutor().getId().equals(f.getAutorId()))
                .filter(l -> f.getAnioDesde() == null || l.getFechaPublicacion().getYear() >=f.getAnioDesde())
                .filter(l -> f.getAnioHasta() == null || l.getFechaPublicacion().getYear() <= f.getAnioHasta())
                .filter(l -> f.getTitulo() == null || f.getTitulo().isBlank()
                || l.getTitulo().toLowerCase().contains(f.getTitulo().toLowerCase()))
                .filter(l -> !f.isSoloClasicos() ||l.getFechaPublicacion().isBefore(haceCincuenta))
                .sorted(comparator);

        if (f.getLimite() != null){
            stream = stream.limit(f.getLimite());
        }
        return stream.toList();
    }

    public Libro buscarPorIsbn(String isbn) {
        return libroRepository.findByIsbn(isbn)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el libro con ISBN " + isbn));
    }

    public Libro crear(Libro libro) {
        // Regla de negocio: el ISBN no se puede repetir
        if (libroRepository.findByIsbn(libro.getIsbn()).isPresent()) {
            throw new IsbnDuplicadoException(libro.getIsbn());
        }
        prepararParaGuardar(libro);
        libroRepository.save(libro);
        return libro;
    }

    /**
     * El libro llega del mapper sin id, porque el DTO no lo lleva.
     * Lo localizamos por ISBN para recuperar su id, que es lo que usa el repositorio.
     */
    public Libro actualizar(Libro libro) {
        Libro existente = buscarPorIsbn(libro.getIsbn());
        libro.setId(existente.getId());
        prepararParaGuardar(libro);
        libroRepository.update(libro);
        return libro;
    }

    public void borrar(String isbn) {
        Libro libro = buscarPorIsbn(isbn);
        libroRepository.delete(libro.getId());
    }

    public Libro prestar(String isbn) {
        Libro libro = buscarPorIsbn(isbn); //si no existe, lanza la exception de respositori
        if (!libroRepository.restarEjemplar(isbn)){ //resta 1 en la bs con la consulta
            throw new SinEjemplaresException("No quedan ejemplares de " + libro.getTitulo());
        }
        libro.setEjemplares(libro.getEjemplares() - 1); // resta en el OBJETO EN MEMORIA
        return libro;
    }

    // Reglas comunes a crear y actualizar
    private void prepararParaGuardar(Libro libro) {
        libro.setTitulo(libro.getTitulo().trim());

        // Regla de negocio: el autor tiene que existir
        Integer autorId = libro.getAutor().getId();
        Autor autor = autorRepository.findById(autorId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el autor indicado"));
        libro.setAutor(autor);   // ahora lleva también el nombre
    }
}