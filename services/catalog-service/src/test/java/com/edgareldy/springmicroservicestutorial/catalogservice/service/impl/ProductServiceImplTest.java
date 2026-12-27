package com.edgareldy.springmicroservicestutorial.catalogservice.service.impl;

import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.edgareldy.springmicroservicestutorial.catalogservice.dto.ProductRequest;
import com.edgareldy.springmicroservicestutorial.catalogservice.dto.ProductResponse;
import com.edgareldy.springmicroservicestutorial.catalogservice.entity.Category;
import com.edgareldy.springmicroservicestutorial.catalogservice.entity.Product;
import com.edgareldy.springmicroservicestutorial.catalogservice.mapper.ProductMapperImpl;
import com.edgareldy.springmicroservicestutorial.catalogservice.repository.CategoryRepository;
import com.edgareldy.springmicroservicestutorial.catalogservice.repository.ProductRepository;
import com.edgareldy.springmicroservicestutorial.commonlib.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Pure Mockito unit tests for {@link ProductServiceImpl}: no Spring context,
 * no database, {@link ProductRepository}/{@link CategoryRepository} are
 * mocked so only this class' own branching logic is exercised (persistence
 * itself is already covered by {@code ProductRepositoryTest}, backed by
 * Testcontainers PostgreSQL). The MapStruct-generated {@link ProductMapperImpl}
 * is instantiated for real (not mocked) and wired manually rather than via
 * {@code @InjectMocks}: {@code componentModel = "spring"} makes MapStruct
 * generate field injection ({@code @Autowired protected CategoryRepository}) on
 * this abstract-class mapper, not a constructor parameter, so the dependency is
 * wired via {@link ReflectionTestUtils#setField} after construction. {@code
 * findById} is the most important case here: {@code order-service} resolves
 * {@code GET /api/v1/catalog/products/{id}} via OpenFeign to validate/price an
 * order, so both the success path and the {@code ResourceNotFoundException}
 * path (mapped to 404 by {@code order-service}'s Feign error handling) matter.
 * <p>
 * Created by Edgar Muhamyangabo on 8/15/26
 * Author : Edgar Muhamyangabo
 * Date : 8/15/26
 * Project : spring-microservices-tutorial
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    private ProductServiceImpl productService;

    @BeforeEach
    void setUp() {
        ProductMapperImpl productMapper = new ProductMapperImpl();
        ReflectionTestUtils.setField(productMapper, "categoryRepository", categoryRepository);
        productService = new ProductServiceImpl(productRepository, productMapper);
    }

    private static Category category(long id) {
        return Category.builder().id(id).categoryName("Books").build();
    }

    @Test
    void _01_ShouldBuildProductAndSave_WhenCategoryIdExists() {
        ProductRequest request = new ProductRequest("Clean Code", new BigDecimal("39.90"), 1L);
        Category category = category(1L);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse created = productService.create(request);

        assertThat(created.productName()).isEqualTo("Clean Code");
        assertThat(created.unitPrice()).isEqualTo(new BigDecimal("39.90"));
        assertThat(created.categoryId()).isEqualTo(1L);

        ArgumentCaptor<Product> savedCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(savedCaptor.capture());
        assertThat(savedCaptor.getValue().getCategory().getId()).isEqualTo(1L);
    }

    @Test
    void _02_ShouldThrowResourceNotFoundExceptionAndNeverSave_WhenCategoryIdDoesNotExist() {
        ProductRequest request = new ProductRequest("Clean Code", new BigDecimal("39.90"), 99L);
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatExceptionOfType(ResourceNotFoundException.class)
                .isThrownBy(() -> productService.create(request));

        verify(productRepository, never()).save(any());
    }

    @Test
    void _03_ShouldDelegateToFindByCategoryId_WhenCategoryIdIsProvided() {
        Pageable pageable = PageRequest.of(0, 10);
        Product product = Product.builder().id(1L).category(category(1L)).productName("Clean Code").unitPrice(new BigDecimal("39.90")).build();
        Page<Product> page = new PageImpl<>(List.of(product), pageable, 1);
        when(productRepository.findByCategoryId(1L, pageable)).thenReturn(page);

        Page<ProductResponse> result = productService.findAll(pageable, 1L);

        assertThat(result.getContent()).containsExactly(new ProductResponse(1L, "Clean Code", new BigDecimal("39.90"), 1L));
        verify(productRepository).findByCategoryId(1L, pageable);
        verify(productRepository, never()).findAll(pageable);
    }

    @Test
    void _04_ShouldDelegateToFindAll_WhenNoCategoryIdIsProvided() {
        Pageable pageable = PageRequest.of(0, 10);
        Product product = Product.builder().id(1L).category(category(1L)).productName("Clean Code").unitPrice(new BigDecimal("39.90")).build();
        Page<Product> page = new PageImpl<>(List.of(product), pageable, 1);
        when(productRepository.findAll(pageable)).thenReturn(page);

        Page<ProductResponse> result = productService.findAll(pageable, null);

        assertThat(result.getContent()).containsExactly(new ProductResponse(1L, "Clean Code", new BigDecimal("39.90"), 1L));
        verify(productRepository).findAll(pageable);
        verify(productRepository, never()).findByCategoryId(any(), any());
    }

    @Test
    void _05_ShouldReturnProductResponse_WhenProductIsFound() {
        Product product = Product.builder().id(1L).category(category(1L)).productName("Clean Code").unitPrice(new BigDecimal("39.90")).build();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThat(productService.findById(1L)).isEqualTo(new ProductResponse(1L, "Clean Code", new BigDecimal("39.90"), 1L));
    }

    @Test
    void _06_ShouldThrowResourceNotFoundException_WhenProductIsNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatExceptionOfType(ResourceNotFoundException.class)
                .isThrownBy(() -> productService.findById(99L));
    }
}
