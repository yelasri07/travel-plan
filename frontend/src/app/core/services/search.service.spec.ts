import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { SearchService } from './search.service';
import { APIS } from '../environments/APIs';
import { SearchFilters } from '../interfaces/search.interface';

describe('SearchService', () => {
  let service: SearchService;
  let httpMock: HttpTestingController;

  const emptyFilters: SearchFilters = {
    country: '', minPrice: null, maxPrice: null, startDate: '', endDate: ''
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), SearchService],
    });
    service = TestBed.inject(SearchService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should call the search endpoint with query, filters and paging', () => {
    // Arrange
    const filters: SearchFilters = {
      country: 'Japan', minPrice: 100, maxPrice: 2000, startDate: '2027-06-01', endDate: '2027-06-30'
    };

    // Act
    service.search('  japan  ', filters, 2, 8).subscribe();

    // Assert
    const request = httpMock.expectOne(req => req.url === APIS.search.search);
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('q')).toBe('japan');
    expect(request.request.params.get('country')).toBe('Japan');
    expect(request.request.params.get('minPrice')).toBe('100');
    expect(request.request.params.get('maxPrice')).toBe('2000');
    expect(request.request.params.get('startDate')).toBe('2027-06-01');
    expect(request.request.params.get('endDate')).toBe('2027-06-30');
    expect(request.request.params.get('page')).toBe('2');
    expect(request.request.params.get('size')).toBe('8');
    request.flush({ content: [] });
  });

  it('should not send empty query or filters', () => {
    // Act
    service.search('   ', emptyFilters, 0, 8).subscribe();

    // Assert
    const request = httpMock.expectOne(req => req.url === APIS.search.search);
    expect(request.request.params.has('q')).toBe(false);
    expect(request.request.params.has('country')).toBe(false);
    expect(request.request.params.has('minPrice')).toBe(false);
    expect(request.request.params.has('maxPrice')).toBe(false);
    expect(request.request.params.has('startDate')).toBe(false);
    expect(request.request.params.has('endDate')).toBe(false);
    expect(request.request.params.get('page')).toBe('0');
    expect(request.request.params.get('size')).toBe('8');
    request.flush({ content: [] });
  });

  it('should call the autocomplete endpoint', () => {
    // Act
    service.autocomplete('jap', 5).subscribe();

    // Assert
    const request = httpMock.expectOne(req => req.url === APIS.search.autocomplete);
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('q')).toBe('jap');
    expect(request.request.params.get('limit')).toBe('5');
    request.flush(['Japan', 'Japan trip']);
  });

  it('should use the default autocomplete limit', () => {
    // Act
    service.autocomplete('jap').subscribe();

    // Assert
    const request = httpMock.expectOne(req => req.url === APIS.search.autocomplete);
    expect(request.request.params.get('limit')).toBe('8');
    request.flush([]);
  });
});
