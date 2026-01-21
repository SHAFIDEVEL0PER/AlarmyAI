.class final Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;
.super Lkotlin/jvm/internal/z;
.source "SourceFile"

# interfaces
.implements Lo70/p;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Landroidx/compose/foundation/BasicTooltip_androidKt;->c(ZLandroidx/compose/foundation/BasicTooltipState;Landroidx/compose/ui/Modifier;Lo70/p;Landroidx/compose/runtime/Composer;II)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = null
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Lkotlin/jvm/internal/z;",
        "Lo70/p<",
        "Landroidx/compose/runtime/Composer;",
        "Ljava/lang/Integer;",
        "Lz60/h0;",
        ">;"
    }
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


# instance fields
.field final synthetic h:Z

.field final synthetic i:Landroidx/compose/foundation/BasicTooltipState;

.field final synthetic j:Landroidx/compose/ui/Modifier;

.field final synthetic k:Lo70/p;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Lo70/p<",
            "Landroidx/compose/runtime/Composer;",
            "Ljava/lang/Integer;",
            "Lz60/h0;",
            ">;"
        }
    .end annotation
.end field

.field final synthetic l:I

.field final synthetic m:I


# direct methods
.method constructor <init>(ZLandroidx/compose/foundation/BasicTooltipState;Landroidx/compose/ui/Modifier;Lo70/p;II)V
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(Z",
            "Landroidx/compose/foundation/BasicTooltipState;",
            "Landroidx/compose/ui/Modifier;",
            "Lo70/p<",
            "-",
            "Landroidx/compose/runtime/Composer;",
            "-",
            "Ljava/lang/Integer;",
            "Lz60/h0;",
            ">;II)V"
        }
    .end annotation

    iput-boolean p1, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;->h:Z

    iput-object p2, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;->i:Landroidx/compose/foundation/BasicTooltipState;

    iput-object p3, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;->j:Landroidx/compose/ui/Modifier;

    iput-object p4, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;->k:Lo70/p;

    iput p5, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;->l:I

    iput p6, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;->m:I

    const/4 p1, 0x2

    invoke-direct {p0, p1}, Lkotlin/jvm/internal/z;-><init>(I)V

    return-void
.end method


# virtual methods
.method public final a(Landroidx/compose/runtime/Composer;I)V
    .locals 7

    iget-boolean v0, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;->h:Z

    iget-object v1, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;->i:Landroidx/compose/foundation/BasicTooltipState;

    iget-object v2, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;->j:Landroidx/compose/ui/Modifier;

    iget-object v3, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;->k:Lo70/p;

    iget p2, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;->l:I

    or-int/lit8 p2, p2, 0x1

    invoke-static {p2}, Landroidx/compose/runtime/RecomposeScopeImplKt;->a(I)I

    move-result v5

    iget v6, p0, Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;->m:I

    move-object v4, p1

    invoke-static/range {v0 .. v6}, Landroidx/compose/foundation/BasicTooltip_androidKt;->e(ZLandroidx/compose/foundation/BasicTooltipState;Landroidx/compose/ui/Modifier;Lo70/p;Landroidx/compose/runtime/Composer;II)V

    return-void
.end method

.method public bridge synthetic invoke(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;
    .locals 0

    check-cast p1, Landroidx/compose/runtime/Composer;

    check-cast p2, Ljava/lang/Number;

    invoke-virtual {p2}, Ljava/lang/Number;->intValue()I

    move-result p2

    invoke-virtual {p0, p1, p2}, Landroidx/compose/foundation/BasicTooltip_androidKt$WrappedAnchor$2;->a(Landroidx/compose/runtime/Composer;I)V

    sget-object p1, Lz60/h0;->a:Lz60/h0;

    return-object p1
.end method
