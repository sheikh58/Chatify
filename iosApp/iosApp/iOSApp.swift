import SwiftUI
import BackgroundTasks

@main
struct iOSApp: App {
    
    init() {
        registerBackgroundTasks()
    }
    
    var body: some Scene {
        WindowGroup {
            ContentView()
                .onReceive(NotificationCenter.default.publisher(for: UIApplication.willEnterForegroundNotification)) { _ in
                    syncPendingMessagesOnForeground()
                }
        }
    }
    
    private func registerBackgroundTasks() {
        BGTaskScheduler.shared.register(forTaskWithIdentifier: "com.chatify.sync", using: nil) { task in
            handleAppRefresh(task: task as! BGAppRefreshTask)
        }
    }
    
    private func scheduleAppRefresh() {
        let request = BGAppRefreshTaskRequest(identifier: "com.chatify.sync")
        request.earliestBeginDate = Date(timeIntervalSinceNow: 15 * 60) // 15 minutes
        try? BGTaskScheduler.shared.submit(request)
    }
    
    private func handleAppRefresh(task: BGAppRefreshTask) {
        scheduleAppRefresh()
        
        let queue = OperationQueue()
        queue.maxConcurrentOperationCount = 1
        
        let operation = BlockOperation {
            syncPendingMessages()
        }
        
        task.expirationHandler = {
            queue.cancelAllOperations()
        }
        
        operation.completionBlock = {
            task.setTaskCompleted(success: !operation.isCancelled)
        }
        
        queue.addOperation(operation)
    }
    
    private func syncPendingMessages() {
        // Call Kotlin sync function
        // This will be bridged from Kotlin
        // For now, the Kotlin sync service handles it
        NotificationCenter.default.post(name: NSNotification.Name("com.chatify.sync.pending"), object: nil)
    }
    
    private func syncPendingMessagesOnForeground() {
        NotificationCenter.default.post(name: NSNotification.Name("com.chatify.sync.pending"), object: nil)
    }
}