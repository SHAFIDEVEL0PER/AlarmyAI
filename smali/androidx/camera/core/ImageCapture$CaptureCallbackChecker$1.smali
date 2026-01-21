.class Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;
.super Ljava/lang/Object;
.source "SourceFile"

# interfaces
.implements Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$CaptureResultListener;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Landroidx/camera/core/ImageCapture$CaptureCallbackChecker;->i(Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$CaptureResultChecker;JJLjava/lang/Object;Landroidx/concurrent/futures/CallbackToFutureAdapter$Completer;)Ljava/lang/Object;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic a:Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$CaptureResultChecker;

.field final synthetic b:Landroidx/concurrent/futures/CallbackToFutureAdapter$Completer;

.field final synthetic c:J

.field final synthetic d:J

.field final synthetic e:Ljava/lang/Object;

.field final synthetic f:Landroidx/camera/core/ImageCapture$CaptureCallbackChecker;


# direct methods
.method constructor <init>(Landroidx/camera/core/ImageCapture$CaptureCallbackChecker;Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$CaptureResultChecker;Landroidx/concurrent/futures/CallbackToFutureAdapter$Completer;JJLjava/lang/Object;)V
    .locals 0

    iput-object p1, p0, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;->f:Landroidx/camera/core/ImageCapture$CaptureCallbackChecker;

    iput-object p2, p0, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;->a:Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$CaptureResultChecker;

    iput-object p3, p0, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;->b:Landroidx/concurrent/futures/CallbackToFutureAdapter$Completer;

    iput-wide p4, p0, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;->c:J

    iput-wide p6, p0, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;->d:J

    iput-object p8, p0, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;->e:Ljava/lang/Object;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public a(Landroidx/camera/core/impl/CameraCaptureResult;)Z
    .locals 5

    iget-object v0, p0, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;->a:Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$CaptureResultChecker;

    invoke-interface {v0, p1}, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$CaptureResultChecker;->a(Landroidx/camera/core/impl/CameraCaptureResult;)Ljava/lang/Object;

    move-result-object p1

    const/4 v0, 0x1

    if-eqz p1, :cond_0

    iget-object v1, p0, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;->b:Landroidx/concurrent/futures/CallbackToFutureAdapter$Completer;

    invoke-virtual {v1, p1}, Landroidx/concurrent/futures/CallbackToFutureAdapter$Completer;->c(Ljava/lang/Object;)Z

    return v0

    :cond_0
    iget-wide v1, p0, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;->c:J

    const-wide/16 v3, 0x0

    cmp-long p1, v1, v3

    if-lez p1, :cond_1

    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v1

    iget-wide v3, p0, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;->c:J

    sub-long/2addr v1, v3

    iget-wide v3, p0, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;->d:J

    cmp-long p1, v1, v3

    if-lez p1, :cond_1

    iget-object p1, p0, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;->b:Landroidx/concurrent/futures/CallbackToFutureAdapter$Completer;

    iget-object v1, p0, Landroidx/camera/core/ImageCapture$CaptureCallbackChecker$1;->e:Ljava/lang/Object;

    invoke-virtual {p1, v1}, Landroidx/concurrent/futures/CallbackToFutureAdapter$Completer;->c(Ljava/lang/Object;)Z

    return v0

    :cond_1
    const/4 p1, 0x0

    return p1
.end method
