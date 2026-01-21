.class public final Lab/e;
.super Ljava/lang/Object;
.source "SourceFile"


# annotations
.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000&\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0008\u0002\n\u0002\u0018\u0002\n\u0002\u0008\u0002\n\u0002\u0018\u0002\n\u0002\u0008\u0006\u0018\u00002\u00020\u0001B\u0017\u0012\u0006\u0010\t\u001a\u00020\u0007\u0012\u0006\u0010\r\u001a\u00020\n\u00a2\u0006\u0004\u0008\u000e\u0010\u000fJ\u0018\u0010\u0005\u001a\u00020\u00042\u0006\u0010\u0003\u001a\u00020\u0002H\u0086B\u00a2\u0006\u0004\u0008\u0005\u0010\u0006R\u0014\u0010\t\u001a\u00020\u00078\u0002X\u0082\u0004\u00a2\u0006\u0006\n\u0004\u0008\u0005\u0010\u0008R\u0014\u0010\r\u001a\u00020\n8\u0002X\u0082\u0004\u00a2\u0006\u0006\n\u0004\u0008\u000b\u0010\u000c\u00a8\u0006\u0010"
    }
    d2 = {
        "Lab/e;",
        "",
        "Lya/a;",
        "wallpaperDataType",
        "Lz60/h0;",
        "a",
        "(Lya/a;Le70/d;)Ljava/lang/Object;",
        "Lza/a;",
        "Lza/a;",
        "wallpaperRepository",
        "Lya/c;",
        "b",
        "Lya/c;",
        "wallpaperInstrumentation",
        "<init>",
        "(Lza/a;Lya/c;)V",
        "domain"
    }
    k = 0x1
    mv = {
        0x1,
        0x9,
        0x0
    }
.end annotation


# instance fields
.field private final a:Lza/a;

.field private final b:Lya/c;


# direct methods
.method public constructor <init>(Lza/a;Lya/c;)V
    .locals 1

    const-string/jumbo v0, "wallpaperRepository"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/x;->j(Ljava/lang/Object;Ljava/lang/String;)V

    const-string/jumbo v0, "wallpaperInstrumentation"

    invoke-static {p2, v0}, Lkotlin/jvm/internal/x;->j(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lab/e;->a:Lza/a;

    iput-object p2, p0, Lab/e;->b:Lya/c;

    return-void
.end method


# virtual methods
.method public final a(Lya/a;Le70/d;)Ljava/lang/Object;
    .locals 5
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Lya/a;",
            "Le70/d<",
            "-",
            "Lz60/h0;",
            ">;)",
            "Ljava/lang/Object;"
        }
    .end annotation

    instance-of v0, p2, Lab/e$a;

    if-eqz v0, :cond_0

    move-object v0, p2

    check-cast v0, Lab/e$a;

    iget v1, v0, Lab/e$a;->p:I

    const/high16 v2, -0x80000000

    and-int v3, v1, v2

    if-eqz v3, :cond_0

    sub-int/2addr v1, v2

    iput v1, v0, Lab/e$a;->p:I

    goto :goto_0

    :cond_0
    new-instance v0, Lab/e$a;

    invoke-direct {v0, p0, p2}, Lab/e$a;-><init>(Lab/e;Le70/d;)V

    :goto_0
    iget-object p2, v0, Lab/e$a;->n:Ljava/lang/Object;

    invoke-static {}, Lf70/b;->f()Ljava/lang/Object;

    move-result-object v1

    iget v2, v0, Lab/e$a;->p:I

    const/4 v3, 0x2

    const/4 v4, 0x1

    if-eqz v2, :cond_3

    if-eq v2, v4, :cond_2

    if-ne v2, v3, :cond_1

    invoke-static {p2}, Lz60/t;->b(Ljava/lang/Object;)V

    goto :goto_2

    :cond_1
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string p2, "call to \'resume\' before \'invoke\' with coroutine"

    invoke-direct {p1, p2}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1

    :cond_2
    iget-object p1, v0, Lab/e$a;->m:Ljava/lang/Object;

    check-cast p1, Lya/a;

    iget-object v2, v0, Lab/e$a;->l:Ljava/lang/Object;

    check-cast v2, Lab/e;

    invoke-static {p2}, Lz60/t;->b(Ljava/lang/Object;)V

    goto :goto_1

    :cond_3
    invoke-static {p2}, Lz60/t;->b(Ljava/lang/Object;)V

    iget-object p2, p0, Lab/e;->a:Lza/a;

    iput-object p0, v0, Lab/e$a;->l:Ljava/lang/Object;

    iput-object p1, v0, Lab/e$a;->m:Ljava/lang/Object;

    iput v4, v0, Lab/e$a;->p:I

    invoke-interface {p2, p1, v0}, Lza/a;->e(Lya/a;Le70/d;)Ljava/lang/Object;

    move-result-object p2

    if-ne p2, v1, :cond_4

    return-object v1

    :cond_4
    move-object v2, p0

    :goto_1
    iget-object p2, v2, Lab/e;->b:Lya/c;

    const/4 v2, 0x0

    iput-object v2, v0, Lab/e$a;->l:Ljava/lang/Object;

    iput-object v2, v0, Lab/e$a;->m:Ljava/lang/Object;

    iput v3, v0, Lab/e$a;->p:I

    invoke-interface {p2, p1, v0}, Lya/c;->a(Lya/a;Le70/d;)Ljava/lang/Object;

    move-result-object p1

    if-ne p1, v1, :cond_5

    return-object v1

    :cond_5
    :goto_2
    sget-object p1, Lz60/h0;->a:Lz60/h0;

    return-object p1
.end method
