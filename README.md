# Chatify - Modern Android Chat Application with MVI Architecture

A production-ready Android application demonstrating best practices in modern app architecture, built with **Kotlin**, **Jetpack Compose**, and the **MVI (Model-View-Intent)** architecture pattern.

## 🎯 Features

✅ **MVI Architecture** - Unidirectional data flow with State, Event, and Reducer patterns  
✅ **Ktor Client** - Type-safe HTTP client with interceptors for logging and authorization  
✅ **Koin Dependency Injection** - Modular, testable dependency management  
✅ **Jetpack Compose** - Modern declarative UI framework  
✅ **Kotlin Coroutines** - Efficient asynchronous operations  
✅ **Sealed Classes** - Type-safe event and result handling  
✅ **Repository Pattern** - Clean separation between data and business logic  
✅ **Use Cases** - Encapsulated business logic  
✅ **Error Handling** - Comprehensive error management at all layers  
✅ **Production Ready** - Best practices for scalability and maintainability

## 🏗️ Project Structure

```
composeApp/src/commonMain/kotlin/com/project/chatify/
├── core/
│   └── network/              # Ktor client setup & interceptors
├── data/
│   ├── api/                  # API service layer
│   ├── model/                # DTOs (Data Transfer Objects)
│   ├── mapper/               # DTO to domain model mappers
│   └── repository/           # Repository pattern implementation
├── domain/
│   ├── model/                # Domain models (business entities)
│   └── usecase/              # Business logic use cases
├── di/                       # Dependency injection (Koin modules)
└── presentation/
    ├── mvi/                  # MVI pattern components
    ├── viewmodel/            # ViewModels with MVI pattern
    ├── screen/               # Compose UI screens
    └── App.kt                # Main app composable
```

## 🚀 Quick Start

### Prerequisites
- Android Studio 2024.1+
- JDK 11 or higher
- Kotlin 2.3.20+

### Build and Run

```bash
# Clone the repository
git clone <repository-url>
cd Chatify

# Build the project
./gradlew build

# Run on Android device or emulator
./gradlew :composeApp:installDebug
```

## 📚 Documentation

- **[ARCHITECTURE.md](./ARCHITECTURE.md)** - Detailed architecture explanation with design patterns and best practices
- **[MVI_PATTERN.md](./MVI_PATTERN.md)** - Complete guide to MVI pattern implementation with examples
- **[API_INTEGRATION.md](./API_INTEGRATION.md)** - Step-by-step guide for adding new API endpoints

## 🔧 Technology Stack

| Layer | Technology | Version |
|-------|-----------|---------|
| UI | Jetpack Compose | 1.10.3 |
| Architecture | MVI Pattern | - |
| HTTP Client | Ktor | 3.0.0 |
| Serialization | Kotlinx Serialization | 1.6.3 |
| DI | Koin | 3.5.6 |
| Async | Kotlin Coroutines | 1.8.1 |
| Language | Kotlin | 2.3.20 |
| Build | Gradle | 8.11.2 |

## 📱 Sample Features

### 1. Authentication Flow
- **Screen**: `LoginScreen`
- **State**: `LoginScreenState`
- **Events**: `LoginScreenEvent`
- Demonstrates email/password login with loading and error states

### 2. Conversations List
- **Screen**: `ConversationsListScreen`
- **State**: `ConversationsListState`
- Shows list of chat conversations with pull-to-refresh

### 3. Messages Screen
- **Screen**: `MessagesScreen`
- **State**: `MessagesScreenState`
- Real-time message display with send functionality

## 🎨 MVI Pattern Overview

### Data Flow
```
User Action → Event → ViewModel → Reducer → New State → UI Recompose
```

### Example: Sending a Message

```kotlin
// 1. User triggers action
MessagesScreen {
    onSendClick = {
        viewModel.handleEvent(MessagesScreenEvent.SendMessage(text))
    }
}

// 2. ViewModel processes event
override fun handleEvent(event: MessagesScreenEvent) {
    when (event) {
        is MessagesScreenEvent.SendMessage -> sendMessage(event.content)
    }
}

// 3. Reducer updates state
fun MessagesScreenState.reduce(event: SendMessage): MessagesScreenState {
    return copy(isSendingMessage = true)
}

// 4. Use case executes business logic
val result = sendMessageUseCase(conversationId, content)

// 5. Reducer applies result
fun MessagesScreenState.reduce(result: Result<Message>): MessagesScreenState {
    return result.fold(
        onSuccess = { msg -> copy(messages = messages + msg) },
        onFailure = { err -> copy(error = err.message) }
    )
}

// 6. UI collects and displays new state
val state by viewModel.state.collectAsState()
MessageBubble(message = state.messages.last())
```

## 🌐 Network Layer

### HTTP Client Setup
```kotlin
// Automatic configuration with:
// - Content negotiation for JSON
// - Request/response logging
// - Authorization header injection
// - Custom header addition
```

### API Service Pattern
```kotlin
sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Failure(val exception: Exception) : ApiResult<Nothing>()
}

// All API calls wrapped for safe error handling
suspend fun sendMessage(...): ApiResult<MessageDto>
```

## 🏭 Dependency Injection

### Koin Modules
```kotlin
// Organized modules for easy management
val networkModule = module { /* ... */ }
val repositoryModule = module { /* ... */ }
val useCaseModule = module { /* ... */ }
val viewModelModule = module { /* ... */ }
```

### Initialization
```kotlin
// In MainActivity
initKoin {
    androidContext(this@MainActivity)
}
```

## 🧪 Testing

### Unit Testing Reducers
```kotlin
@Test
fun testSendMessageReducer() {
    val state = MessagesScreenState()
    val newState = state.reduce(MessagesScreenEvent.SendMessage("hello"))
    
    assertTrue(newState.isSendingMessage)
}
```

### ViewModel Testing
```kotlin
@Test
fun testSendMessage() = runTest {
    val viewModel = MessagesScreenViewModel(mockUseCase)
    viewModel.handleEvent(MessagesScreenEvent.SendMessage("hello"))
    
    advanceUntilIdle()
    
    assertEquals(1, viewModel.state.value.messages.size)
}
```

## 📦 Adding New Features

Follow these steps to add a new feature:

1. **Create Domain Model** → Define business entity
2. **Create API Models** → Define DTOs and requests
3. **Add API Endpoint** → Implement in `ChatApiService`
4. **Create Repository Method** → Add to `ChatRepository`
5. **Create Use Case** → Encapsulate business logic
6. **Create State/Events** → Define MVI components
7. **Create Reducer** → Implement state transitions
8. **Create ViewModel** → Orchestrate events and use cases
9. **Build UI Screen** → Create Compose screen
10. **Register in Koin** → Add to DI modules

See [API_INTEGRATION.md](./API_INTEGRATION.md) for detailed guide.

## 🔐 Security Considerations

- Store auth tokens in secure storage (EncryptedSharedPreferences)
- Use HTTPS for all API calls
- Validate all user inputs
- Implement certificate pinning for production
- Add token refresh logic
- Clear sensitive data on logout

## 📈 Performance Tips

- Use `LazyColumn` for long lists
- Implement pagination for large datasets
- Optimize Compose recomposition
- Use `remember` and `derivedStateOf` wisely
- Implement request/response caching
- Use proper coroutine scope management

## 🚨 Common Issues & Solutions

### Issue: Headers not added to requests
**Solution**: Verify interceptor is installed in `HttpClientFactory.create()`

### Issue: Serialization errors
**Solution**: Check DTOs have `@Serializable` annotation and use `@SerialName` for non-standard naming

### Issue: Memory leaks with coroutines
**Solution**: Always use `viewModelScope.launch` instead of `GlobalScope.launch`

### Issue: Recomposition loops
**Solution**: Ensure derived state properties are computed from state, not created inline

## 📖 Learning Resources

- [MVI Architecture Pattern](https://medium.com/uptech-team/mvc-mvp-mvi-mvm-update-how-to-choose-the-right-architecture-pattern-for-android-ea89718e6c45)
- [Ktor Client Documentation](https://ktor.io/docs/client-create-and-configure.html)
- [Koin Official Guide](https://insert-koin.io/)
- [Jetpack Compose Documentation](https://developer.android.com/jetpack/compose)
- [Kotlin Coroutines Guide](https://kotlinlang.org/docs/coroutines-overview.html)
- [Kotlin Flow Documentation](https://kotlinlang.org/docs/flow.html)

## 🎓 Best Practices Demonstrated

✅ **Unidirectional Data Flow** - Single direction of state updates  
✅ **Immutable State** - All state objects are immutable  
✅ **Type Safety** - Extensive use of sealed classes and data classes  
✅ **Error Handling** - Comprehensive error management at all layers  
✅ **Separation of Concerns** - Clear layer responsibilities  
✅ **Dependency Injection** - Loose coupling, easy testing  
✅ **Pure Functions** - Reducers have no side effects  
✅ **Resource Management** - Proper lifecycle handling  
✅ **Code Organization** - Logical package structure  
✅ **Documentation** - Clear comments and documentation  

## 🤝 Contributing

Contributions are welcome! Please follow these guidelines:
1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Write tests for new functionality
5. Submit a pull request

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

## 👨‍💻 Author

Built with ❤️ as a reference implementation for modern Android architecture patterns.

---

**⭐ If you find this project helpful, please star it on GitHub!**
