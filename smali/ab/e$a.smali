.class final Lab/e$a;
.super Lkotlin/coroutines/jvm/internal/d;
.source "SourceFile"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lab/e;->a(Lya/a;Le70/d;)Ljava/lang/Object;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = null
.end annotation

.annotation runtime Lkotlin/Metadata;
    k = 0x3
    mv = {
        0x1,
        0x9,
        0x0
    }
    xi = 0x30
.end annotation

.annotation runtime Lkotlin/coroutines/jvm/internal/f;
    c = "com.alarmy.wallpaper.domain.usecase.SetWallpaperUseCase"
    f = "SetWallpaperUseCase.kt"
    l = {
        0xc,
        0xd
    }
    m = "invoke"
.end annotation


# instance fields
.field l:Ljava/lang/Object;

.field m:Ljava/lang/Object;

.field synthetic n:Ljava/lang/Object;

.field final synthetic o:Lab/e;

.field p:I


# direct methods
.method constructor <init>(Lab/e;Le70/d;)V
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Lab/e;",
            "Le70/d<",
            "-",
            "Lab/e$a;",
            ">;)V"
        }
    .end annotation

    iput-object p1, p0, Lab/e$a;->o:Lab/e;

    invoke-direct {p0, p2}, Lkotlin/coroutines/jvm/internal/d;-><init>(Le70/d;)V

    return-void
.end method


# virtual methods
.method public final invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;
    .locals 1

    iput-object p1, p0, Lab/e$a;->n:Ljava/lang/Object;

    iget p1, p0, Lab/e$a;->p:I

    const/high16 v0, -0x80000000

    or-int/2addr p1, v0

    iput p1, p0, Lab/e$a;->p:I

    iget-object p1, p0, Lab/e$a;->o:Lab/e;

    const/4 v0, 0x0

    invoke-virtual {p1, v0, p0}, Lab/e;->a(Lya/a;Le70/d;)Ljava/lang/Object;

    move-result-object p1

    return-object p1
.end method
