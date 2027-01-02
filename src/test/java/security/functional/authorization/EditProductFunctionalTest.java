package security.functional.authorization;

import Controller.EditProduct;
import Model.ProductBean;
import Model.ProductDAO;
import Model.UserBean;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Part;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import security.functional.BaseFunctionalTest;
import security.functional.ServletTestSupport;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

/**
 * Test funzionali di sicurezza per EditProduct.
 */
@DisplayName("EditProduct - Test funzionale di sicurezza")
class EditProductFunctionalTest extends BaseFunctionalTest {

    private ServletTestSupport support;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        support = new ServletTestSupport() {};
        support.setUpBase();

        executeSql("INSERT INTO Prodotto (Nome, Descrizione, Prezzo, Quantita_Disponibile, Sconto, Immagine, Categoria) " +
                "VALUES ('Ryzen 5', 'CPU AMD', 299.99, 10, 0, '/img/ryzen.png', 'CPU')");

        when(support.request.getRequestDispatcher("index.jsp")).thenReturn(support.dispatcher);
        when(support.request.getRequestDispatcher("/WEB-INF/error.jsp")).thenReturn(support.dispatcher);
    }

    @Test
    @DisplayName("SECURITY: EditProduct richiede admin")
    void testAdminRichiesto() throws Exception {

        when(support.session.getAttribute("user")).thenReturn(support.createNormalUser());

        EditProduct servlet = new EditProduct();
        support.invokeDoPost(servlet, support.request, support.response);

        verify(support.request).getRequestDispatcher("index.jsp");
    }


    @Test
    @DisplayName("FIXED: EditProduct gestisce utente anonimo senza NPE")
    void testUtenteAnonimo()  {
        when(support.session.getAttribute("user")).thenReturn(null);

        EditProduct servlet = new EditProduct();


        assertDoesNotThrow(() ->
                support.invokeDoPost(servlet, support.request, support.response)
        );


        verify(support.request).getRequestDispatcher("index.jsp");
    }

    @Test
    @DisplayName("FIXED: EditProduct con admin non crasha su input invalido")
    void testAdminInputInvalido()  {
        when(support.session.getAttribute("user")).thenReturn(support.createAdminUser());
        when(support.request.getParameter("id")).thenReturn("1");
        when(support.request.getParameter("name")).thenReturn("");
        when(support.request.getParameter("description")).thenReturn("");
        when(support.request.getParameter("price")).thenReturn("abc");
        when(support.request.getParameter("quantity")).thenReturn("x");
        when(support.request.getParameter("sales")).thenReturn("y");
        when(support.request.getParameter("category")).thenReturn("");

        EditProduct servlet = new EditProduct();


        assertDoesNotThrow(() ->
                support.invokeDoPost(servlet, support.request, support.response)
        );

        // Verifica che venga mostrata la pagina di errore (grazie all'early return)
        verify(support.request).getRequestDispatcher("/WEB-INF/error.jsp");
    }

    // ServletContext mockato: part.write() scrive nella directory temporanea
    @Test
    @DisplayName("EditProduct modifica prodotto e carica immagine correttamente")
    void testEditProductUploadSuccess() throws Exception {

        UserBean admin = new UserBean();
        admin.setAdmin("true");
        when(support.session.getAttribute("user")).thenReturn(admin);


        when(support.request.getParameter("id")).thenReturn("1");
        when(support.request.getParameter("name")).thenReturn("CPU Modificata");
        when(support.request.getParameter("description")).thenReturn("Nuova Descrizione");
        when(support.request.getParameter("price")).thenReturn("299.99");
        when(support.request.getParameter("quantity")).thenReturn("20");
        when(support.request.getParameter("sales")).thenReturn("10");
        when(support.request.getParameter("category")).thenReturn("CPU");


        Part mockPart = mock(Part.class);
        when(mockPart.getSubmittedFileName()).thenReturn("nuova_immagine.jpg");
        when(support.request.getPart("image")).thenReturn(mockPart);


        ServletContext mockContext = mock(ServletContext.class);
        when(mockContext.getRealPath("")).thenReturn(System.getProperty("java.io.tmpdir"));


        EditProduct servlet = spy(new EditProduct());
        doReturn(mockContext).when(servlet).getServletContext();


        support.invokeDoPost(servlet, support.request, support.response);


        verify(mockPart).write(anyString());

        // Verifica che il prodotto sia stato salvato (usando il DB H2)
        ProductDAO dao = new ProductDAO();
        ProductBean modifiedProduct = dao.doRetrieveById(1);
        assertThat(modifiedProduct.getName()).isEqualTo("CPU Modificata");
        assertThat(modifiedProduct.getPrice()).isEqualTo(299.99);
        assertThat(modifiedProduct.getImage()).contains("nuova_immagine.jpg");


        verify(support.response).sendRedirect("products-servlet");
    }

    @Test
    @DisplayName("EditProduct gestisce errore su getPart (ServletException)")
    void testEditProductGetPartException() throws Exception {
        UserBean admin = new UserBean();
        admin.setAdmin("true");
        when(support.session.getAttribute("user")).thenReturn(admin);
        when(support.request.getParameter("id")).thenReturn("1");
        when(support.request.getParameter("name")).thenReturn("CPU Mod");
        when(support.request.getParameter("description")).thenReturn("Desc");
        when(support.request.getParameter("price")).thenReturn("10.0");
        when(support.request.getParameter("quantity")).thenReturn("1");
        when(support.request.getParameter("sales")).thenReturn("0");
        when(support.request.getParameter("category")).thenReturn("CPU");

        // Forza l'eccezione su getPart
        when(support.request.getPart("image")).thenThrow(new ServletException("Errore"));

        EditProduct servlet = new EditProduct();
        support.invokeDoPost(servlet, support.request, support.response);

        verify(support.request).getRequestDispatcher("/WEB-INF/error.jsp");
    }

    @Test
    @DisplayName("EditProduct mantiene immagine se nessun file caricato")
    void testEditProductNoImageUpload() throws Exception {
        UserBean admin = new UserBean();
        admin.setAdmin("true");
        when(support.session.getAttribute("user")).thenReturn(admin);

        when(support.request.getParameter("id")).thenReturn("1");
        when(support.request.getParameter("name")).thenReturn("CPU senza img");
        when(support.request.getParameter("description")).thenReturn("Desc");
        when(support.request.getParameter("price")).thenReturn("10.0");
        when(support.request.getParameter("quantity")).thenReturn("1");
        when(support.request.getParameter("sales")).thenReturn("0");
        when(support.request.getParameter("category")).thenReturn("CPU");


        Part mockPart = mock(Part.class);
        when(mockPart.getSubmittedFileName()).thenReturn(""); // Stringa vuota
        when(support.request.getPart("image")).thenReturn(mockPart);

        EditProduct servlet = new EditProduct();
        support.invokeDoPost(servlet, support.request, support.response);

        // Verifica che il prodotto sia stato modificato mantenendo l'immagine originale (che nel setup è '/img/ryzen.png')
        ProductDAO dao = new ProductDAO();
        ProductBean p = dao.doRetrieveById(1);
        assertThat(p.getImage()).isEqualTo("/img/ryzen.png");
    }
}