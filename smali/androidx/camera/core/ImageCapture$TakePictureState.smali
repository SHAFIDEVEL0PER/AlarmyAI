.class final Landroidx/camera/core/ImageCapture$TakePictureState;
.super Ljava/lang/Object;
.source "SourceFile"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Landroidx/camera/core/ImageCapture;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "TakePictureState"
.end annotation


# instance fields
.field a:Landroidx/camera/core/impl/CameraCaptureResult;

.field b:Z

.field c:Z

.field d:Z


# direct methods
.method constructor <init>()V
    .locals 1

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    invoke-static {}, Landroidx/camera/core/impl/CameraCaptureResult$EmptyCameraCaptureResult;->h()Landroidx/camera/core/impl/CameraCaptureResult;

    move-result-object v0

    iput-object v0, p0, Landroidx/camera/core/ImageCapture$TakePictureState;->a:Landroidx/camera/core/impl/CameraCaptureResult;

    const/4 v0, 0x0

    iput-boolean v0, p0, Landroidx/camera/core/ImageCapture$TakePictureState;->b:Z

    iput-boolean v0, p0, Landroidx/camera/core/ImageCapture$TakePictureState;->c:Z

    iput-boolean v0, p0, Landroidx/camera/core/ImageCapture$TakePictureState;->d:Z

    return-void
.end method
