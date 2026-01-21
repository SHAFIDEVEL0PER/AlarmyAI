.class final Lac/a$c;
.super Lkotlin/coroutines/jvm/internal/d;
.source "SourceFile"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lac/a;->f(Lhc/f$a;Le70/d;)Ljava/lang/Object;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = null
.end annotation

.annotation runtime Lkotlin/Metadata;
    k = 0x3
    mv = {
        0x1,
        0x8,
        0x0
    }
    xi = 0x30
.end annotation

.annotation runtime Lkotlin/coroutines/jvm/internal/f;
    c = "com.amplitude.android.migration.AndroidStorageMigration"
    f = "AndroidStorageMigration.kt"
    l = {
        0x44,
        0x4a
    }
    m = "moveSimpleValue"
.end annotation


# instance fields
.field l:Ljava/lang/Object;

.field m:Ljava/lang/Object;

.field synthetic n:Ljava/lang/Object;

.field final synthetic o:Lac/a;

.field p:I


# direct methods
.method constructor <init>(Lac/a;Le70/d;)V
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Lac/a;",
            "Le70/d<",
            "-",
            "Lac/a$c;",
            ">;)V"
        }
    .end annotation

    iput-object p1, p0, Lac/a$c;->o:Lac/a;

    invoke-direct {p0, p2}, Lkotlin/coroutines/jvm/internal/d;-><init>(Le70/d;)V

    return-void
.end method


# virtual methods
.method public final invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;
    .locals 1

    iput-object p1, p0, Lac/a$c;->n:Ljava/lang/Object;

    iget p1, p0, Lac/a$c;->p:I

    const/high16 v0, -0x80000000

    or-int/2addr p1, v0

    iput p1, p0, Lac/a$c;->p:I

    iget-object p1, p0, Lac/a$c;->o:Lac/a;

    const/4 v0, 0x0

    invoke-static {p1, v0, p0}, Lac/a;->b(Lac/a;Lhc/f$a;Le70/d;)Ljava/lang/Object;

    move-result-object p1

    return-object p1
.end method
