package org.skroutz.scraper.skroutzwebscraper.specs.scraping

import org.skroutz.scraper.skroutzwebscraper.scraping.infrastructure.dto.ScraperRequestDto
import org.skroutz.scraper.skroutzwebscraper.utils.base.BaseFunctionalSpec


class ScrapeProductsFunctionalSpec extends BaseFunctionalSpec {

    def "Scrape products with single, happy path"() {
        given:
            ScraperRequestDto requestDto = ScraperRequestDto.builder()
                    .url("http://localhost:8081/products-page.html")
                    .category("electronics")
                    .build()

        when:
            def response = webActor.scrapeProducts(requestDto, false)
            webActor.waitForJobCompletion(response)

        then:
            def products = productRepository.findAll()
            assert products.size() == 4

        and: "all product URLs should start with base URL"
            assert products.every { it.url.startsWith("http://localhost:8081") }

        and: "all products should have the category set"
            assert products.every { it.category == "electronics" }
    }

    def "Scrape products, sponsored and featured products are excluded"() {
        given:
            ScraperRequestDto requestDto = ScraperRequestDto.builder()
                    .url("http://localhost:8081/products-page-sponsored.html")
                    .category("electronics")
                    .build()

        when:
            def response = webActor.scrapeProducts(requestDto, false)
            webActor.waitForJobCompletion(response)

        then:
            def products = productRepository.findAll()
            assert products.size() == 2

        and: "featured products (product_url with from=featured) are not persisted"
            assert products.every { !it.url.contains("from=featured") }

        and: "sponsored products (with sponsored_product_id) are not persisted"
            assert products.every { it.title != "Sponsored Product" }

        and: "only organic products are persisted"
            assert products*.title.containsAll(["Organic Product", "Another Organic Product"])
    }

    def "Scrape products, happy path with all pages"() {
        given:
            ScraperRequestDto requestDto = ScraperRequestDto.builder()
                    .url("http://localhost:8081//products-page.html")
                    .category("smartphones")
                    .build()

        when:
            def response = webActor.scrapeProducts(requestDto, true)
            webActor.waitForJobCompletion(response)

        then:
            def products = productRepository.findAll()
            assert products.size() == 15

        and: "all product URLs should start with base URL"
            assert products.every { it.url.startsWith("http://localhost:8081") }

        and: "all products should have the category set"
            assert products.every { it.category == "smartphones" }
    }
}
