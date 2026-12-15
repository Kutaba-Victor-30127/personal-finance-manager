package ro.kutaba.finance.transaction;

import ro.kutaba.finance.category.Category;

import org.springframework.stereotype.Service;
import ro.kutaba.finance.user.User;
import ro.kutaba.finance.category.CategoryRepository;
import ro.kutaba.finance.exception.CategoryNotFoundException;
import ro.kutaba.finance.exception.InvalidRequestException;
import ro.kutaba.finance.exception.TransactionNotFoundException;
import ro.kutaba.finance.security.CurrentUserService;

import java.util.Set;

import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionServiceImpl implements TransactionService {

    // sortBy comes straight from the query string: only these fields may be used,
    // anything else would reach JPA and fail with a 500
    private static final Set<String> SORTABLE_FIELDS = Set.of("date", "amount", "title", "type");


    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final CurrentUserService currentUserService;

    public TransactionServiceImpl(TransactionRepository transactionRepository, CategoryRepository categoryRepository, CurrentUserService currentUserService) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.currentUserService = currentUserService;
    }

    @Override
    public TransactionResponse create(CreateTransactionRequest request) {
        
        User user = currentUserService.getCurrentUser();

        Category category = getCategory(request.categoryId(), user);

        Transaction transaction = new Transaction();
        transaction.setTitle(request.title());
        transaction.setDescription(request.description());
        transaction.setAmount(request.amount());
        transaction.setDate(request.date());
        transaction.setType(request.type());
        transaction.setCategory(category);
        transaction.setUser(user);

        Transaction saved = transactionRepository.save(transaction);
        
        return TransactionMapper.toResponse(saved);
    }  
    
    @Override
    @Transactional(readOnly = true)
    public Page<TransactionResponse> getAll(
                        int page, 
                        int size,
                        String sortBy,
                        String sortDir,
                        TransactionFilter filter) {

        User user = currentUserService.getCurrentUser();

        if (!SORTABLE_FIELDS.contains(sortBy)) {
            throw new InvalidRequestException(
                    "Cannot sort by '" + sortBy + "'. Allowed: date, amount, title, type");
        }

        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() 
                                                    : Sort.by(sortBy).descending();
                    
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Transaction> transactionsPage =
                    transactionRepository.findAll(
                            TransactionSpecification.withFilter(filter, user), 
                            pageable);

        return transactionsPage.map(TransactionMapper::toResponse);
    }
    

    @Override
    @Transactional
    public TransactionResponse update(Long id, CreateTransactionRequest request) {

        User currentUser = currentUserService.getCurrentUser();

        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(TransactionNotFoundException::new);

        validateOwner(transaction, currentUser);

        Category category = getCategory(request.categoryId(), currentUser);

        transaction.setTitle(request.title());
        transaction.setDescription(request.description());
        transaction.setAmount(request.amount());
        transaction.setDate(request.date());
        transaction.setType(request.type());
        transaction.setCategory(category);

        Transaction updated = transactionRepository.save(transaction);
        
        return TransactionMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        User currentUser = currentUserService.getCurrentUser();

        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(TransactionNotFoundException::new);
        
        validateOwner(transaction, currentUser);
        
        transactionRepository.delete(transaction);
    }

    private Category getCategory(Long id, User currentUser) {
        return categoryRepository
                .findByIdAndUser(id, currentUser)
                .orElseThrow(CategoryNotFoundException::new);
    }

    // Another user's transaction is reported exactly like a missing one (404, not 403),
    // so the API never confirms that a given transaction id exists
    private void validateOwner(Transaction transaction, User currentUser){
        
        if (!transaction.getUser().getId().equals(currentUser.getId())) {
            throw new TransactionNotFoundException();
        }
    }
}
