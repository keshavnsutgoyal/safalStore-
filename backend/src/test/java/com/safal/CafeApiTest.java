package com.safal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.safal.controller.AuthController;
import com.safal.controller.MenuController;
import com.safal.controller.OrderController;
import com.safal.model.CustomerOrder;
import com.safal.model.MenuItem;
import com.safal.repo.CustomerOrderRepository;
import com.safal.repo.MenuItemRepository;
import com.safal.service.AuthService;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest({AuthController.class, MenuController.class, OrderController.class})
@Import(AuthService.class)
class CafeApiTest {
  private static final String ORIGIN = "http://localhost";

  @Autowired
  MockMvc mvc;

  @MockBean
  MenuItemRepository menuRepo;

  @MockBean
  CustomerOrderRepository orderRepo;

  private static MenuItem sampleDish() {
    MenuItem item = new MenuItem();
    item.setId(101);
    item.setName("Normal Maggi");
    item.setCategory("Food");
    item.setGroup("Maggi");
    item.setPortion("");
    item.setImage("/images/maggi.jpg");
    item.setAvailable(true);
    item.setVariants(List.of(new MenuItem.Variant("Regular", 40)));
    return item;
  }

  private Cookie loginAsAdmin() throws Exception {
    mvc.perform(post("/api/auth/login")
            .header("Origin", "https://evil.test")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"adminsafalnsut@gmail.com\",\"password\":\"123456789101112\"}"))
        .andExpect(status().isForbidden());

    MvcResult res = mvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"adminsafalnsut@gmail.com\",\"password\":\"123456789101112\"}"))
        .andExpect(status().isOk())
        .andReturn();
    return res.getResponse().getCookie("safal_admin");
  }

  @Test
  void menuEndpointReturnsItemsAndBusinessPhone() throws Exception {
    when(menuRepo.findAll(any(Sort.class))).thenReturn(List.of(sampleDish()));
    mvc.perform(get("/api/menu"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.phone").value("919548844115"))
        .andExpect(jsonPath("$.menu[0].name").value("Normal Maggi"))
        .andExpect(jsonPath("$.menu[0].image").value("/images/maggi.jpg"));
  }

  @Test
  void adminCanAddAndEditDishPriceAndPhoto() throws Exception {
    Cookie session = loginAsAdmin();
    when(menuRepo.findTopByOrderByIdDesc()).thenReturn(Optional.of(sampleDish()));

    mvc.perform(post("/api/admin/menu")
            .header("Origin", ORIGIN)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Bun Maska\",\"category\":\"Food\",\"portion\":\"\",\"available\":true,\"variants\":[{\"label\":\"Regular\",\"price\":35}]}"))
        .andExpect(status().isUnauthorized());

    mvc.perform(post("/api/admin/menu")
            .cookie(session)
            .header("Origin", ORIGIN)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Bun Maska\",\"category\":\"Food\",\"portion\":\"\",\"available\":true,\"image\":\"/images/sandwich.jpg\",\"variants\":[{\"label\":\"Regular\",\"price\":35}]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(102));

    when(menuRepo.findById(101)).thenReturn(Optional.of(sampleDish()));
    mvc.perform(put("/api/admin/menu/101")
            .cookie(session)
            .header("Origin", ORIGIN)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Normal Maggi\",\"category\":\"Food\",\"portion\":\"\",\"available\":true,\"image\":\"/images/pasta.jpg\",\"variants\":[{\"label\":\"Regular\",\"price\":45}]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(101));
  }

  @Test
  void orderComputesTotalFromMenuAndSavesPhoneBeforeWhatsApp() throws Exception {
    when(menuRepo.findById(101)).thenReturn(Optional.of(sampleDish()));

    mvc.perform(post("/api/orders")
            .header("Origin", ORIGIN)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"customerName\":\"\",\"customerPhone\":\"9876543210\",\"note\":\"\",\"items\":[{\"id\":101,\"variantIndex\":0,\"quantity\":2}]}"))
        .andExpect(status().isBadRequest());

    mvc.perform(post("/api/orders")
            .header("Origin", ORIGIN)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"customerName\":\"Keshav\",\"customerPhone\":\"123\",\"note\":\"\",\"items\":[{\"id\":101,\"variantIndex\":0,\"quantity\":2}]}"))
        .andExpect(status().isBadRequest());

    mvc.perform(post("/api/orders")
            .header("Origin", ORIGIN)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"customerName\":\"Keshav\",\"customerPhone\":\"9876543210\",\"note\":\"Less spicy\",\"items\":[{\"id\":101,\"variantIndex\":0,\"quantity\":2}]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.orderId").value("SAFAL-1001"))
        .andExpect(jsonPath("$.total").value(80.0))
        .andExpect(jsonPath("$.whatsappUrl").value(org.hamcrest.Matchers.startsWith("https://wa.me/919548844115?text=")));

    ArgumentCaptor<CustomerOrder> captor = ArgumentCaptor.forClass(CustomerOrder.class);
    verify(orderRepo).save(captor.capture());
    org.assertj.core.api.Assertions.assertThat(captor.getValue().getCustomerName()).isEqualTo("Keshav");
    org.assertj.core.api.Assertions.assertThat(captor.getValue().getCustomerPhone()).isEqualTo("9876543210");
    org.assertj.core.api.Assertions.assertThat(captor.getValue().getTotal()).isEqualTo(80.0);
  }
}
