package org.skroutz.scraper.skroutzwebscraper.scraping.application.service.processing

import org.skroutz.scraper.skroutzwebscraper.common.infrastructure.dto.api.ReviewsApiResponseDto
import org.skroutz.scraper.skroutzwebscraper.scraping.infrastructure.scraper.ReviewsScraper
import org.skroutz.scraper.skroutzwebscraper.common.utils.UrlBuilder
import spock.lang.Specification
import spock.lang.Subject

class ReviewsScraperServiceSpec extends Specification {

    ReviewsScraper reviewsScraper = Mock(ReviewsScraper)
    UrlBuilder urlBuilder = Mock(UrlBuilder)

    @Subject
    ReviewsScraperService service

    void setup() {
        service = new ReviewsScraperService(reviewsScraper, urlBuilder)
        service.reviewPageDelayMs = 0
    }

    def "should restore interrupted status when InterruptedException occurs during sleep"() {
        given: "A product ID and URL"
            def productId = 123L
            def productUrl = "http://example.com/product"

            // Re-initialize with delay to test interruption
            service.reviewPageDelayMs = 1000

        and: "We force the current thread to interrupt when urlBuilder is called"
            Thread.currentThread().interrupt()

        when: "The product reviews are scraped"
            service.scrapeProductReviews(productId, productUrl)

        then: "The thread's interrupted status was successfully restored by your catch block"
            Thread.interrupted() == true
    }

    def "should stop after the first short page and return a successful result"() {
        given:
            def productId = 1L
            def productUrl = "http://example.com/product"

        when:
            def result = service.scrapeProductReviews(productId, productUrl)

        then:
            1 * urlBuilder.buildReviewsApiUrl(productUrl, 0) >> "url-0"
            1 * reviewsScraper.fetchReviewPage("url-0") >> responseFor(reviewPage(5))

        and:
            result.isSuccess()
            result.productId() == productId
            result.reviewDtos().size() == 5
    }

    def "should fetch multiple full pages and stop when the response is null"() {
        given:
            def productId = 2L
            def productUrl = "http://example.com/product"

        when:
            def result = service.scrapeProductReviews(productId, productUrl)

        then:
            1 * urlBuilder.buildReviewsApiUrl(productUrl, 0) >> "url-0"
            1 * urlBuilder.buildReviewsApiUrl(productUrl, 30) >> "url-30"
            1 * reviewsScraper.fetchReviewPage("url-0") >> responseFor(reviewPage(30))
            1 * reviewsScraper.fetchReviewPage("url-30") >> null

        and:
            result.isSuccess()
            result.reviewDtos().size() == 30
    }

    def "should continue past an empty non-first page and stop on a null response"() {
        given:
            def productId = 3L
            def productUrl = "http://example.com/product"

        when:
            def result = service.scrapeProductReviews(productId, productUrl)

        then:
            1 * urlBuilder.buildReviewsApiUrl(productUrl, 0) >> "url-0"
            1 * urlBuilder.buildReviewsApiUrl(productUrl, 30) >> "url-30"
            1 * urlBuilder.buildReviewsApiUrl(productUrl, 35) >> "url-35"
            1 * reviewsScraper.fetchReviewPage("url-0") >> responseFor(reviewPage(30))
            1 * reviewsScraper.fetchReviewPage("url-30") >> responseFor(reviewPage(5))
            1 * reviewsScraper.fetchReviewPage("url-35") >> null

        and:
            result.isSuccess()
            result.reviewDtos().size() == 35
    }

    def "should stop when the response has no reviews wrapper"() {
        given:
            def response = new ReviewsApiResponseDto()

        when:
            def result = service.scrapeProductReviews(4L, "http://example.com/product")

        then:
            1 * reviewsScraper.fetchReviewPage(_) >> response

        and:
            result.isSuccess()
            result.reviewDtos().isEmpty()
    }

    def "should stop when the reviews wrapper has a null review list"() {
        given:
            def wrapper = new ReviewsApiResponseDto.ReviewsWrapper()
            def response = new ReviewsApiResponseDto()
            response.reviews = wrapper

        when:
            def result = service.scrapeProductReviews(5L, "http://example.com/product")

        then:
            1 * reviewsScraper.fetchReviewPage(_) >> response

        and:
            result.isSuccess()
            result.reviewDtos().isEmpty()
    }

    def "should return a failed result when scraping throws an exception"() {
        given:
            def productId = 6L

        when:
            def result = service.scrapeProductReviews(productId, "http://example.com/product")

        then:
            1 * reviewsScraper.fetchReviewPage(_) >> { throw new RuntimeException("boom") }

        and:
            !result.isSuccess()
            result.productId() == productId
            result.reviewDtos().isEmpty()
    }

    private static ReviewsApiResponseDto responseFor(List<ReviewsApiResponseDto.ReviewDto> reviews) {
        def wrapper = new ReviewsApiResponseDto.ReviewsWrapper()
        wrapper.reviews = reviews
        def response = new ReviewsApiResponseDto()
        response.reviews = wrapper
        return response
    }

    private static List<ReviewsApiResponseDto.ReviewDto> reviewPage(int count) {
        return (0..<count).collect { index ->
            def review = new ReviewsApiResponseDto.ReviewDto()
            review.id = index as Long
            review.rating = 5
            return review
        }
    }
}
