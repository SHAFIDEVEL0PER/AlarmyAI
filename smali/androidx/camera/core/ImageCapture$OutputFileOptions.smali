.class public final Landroidx/camera/core/ImageCapture$OutputFileOptions;
.super Ljava/lang/Object;
.source "SourceFile"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Landroidx/camera/core/ImageCapture;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x19
    name = "OutputFileOptions"
.end annotation

.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Landroidx/camera/core/ImageCapture$OutputFileOptions$Builder;
    }
.end annotation


# instance fields
.field private final a:Ljava/io/File;

.field private final b:Landroid/content/ContentResolver;

.field private final c:Landroid/net/Uri;

.field private final d:Landroid/content/ContentValues;

.field private final e:Ljava/io/OutputStream;

.field private final f:Landroidx/camera/core/ImageCapture$Metadata;


# virtual methods
.method a()Landroid/content/ContentResolver;
    .locals 1

    iget-object v0, p0, Landroidx/camera/core/ImageCapture$OutputFileOptions;->b:Landroid/content/ContentResolver;

    return-object v0
.end method

.method b()Landroid/content/ContentValues;
    .locals 1

    iget-object v0, p0, Landroidx/camera/core/ImageCapture$OutputFileOptions;->d:Landroid/content/ContentValues;

    return-object v0
.end method

.method c()Ljava/io/File;
    .locals 1

    iget-object v0, p0, Landroidx/camera/core/ImageCapture$OutputFileOptions;->a:Ljava/io/File;

    return-object v0
.end method

.method public d()Landroidx/camera/core/ImageCapture$Metadata;
    .locals 1

    iget-object v0, p0, Landroidx/camera/core/ImageCapture$OutputFileOptions;->f:Landroidx/camera/core/ImageCapture$Metadata;

    return-object v0
.end method

.method e()Ljava/io/OutputStream;
    .locals 1

    iget-object v0, p0, Landroidx/camera/core/ImageCapture$OutputFileOptions;->e:Ljava/io/OutputStream;

    return-object v0
.end method

.method f()Landroid/net/Uri;
    .locals 1

    iget-object v0, p0, Landroidx/camera/core/ImageCapture$OutputFileOptions;->c:Landroid/net/Uri;

    return-object v0
.end method
